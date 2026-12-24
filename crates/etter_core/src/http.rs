use std::io::{Read, Write};
use std::net::TcpStream;
use std::time::Duration;

use serde_json::Value;

use crate::{EtterError, Result};

pub(crate) fn post_json(url: &str, body: &Value) -> Result<Value> {
    let url = HttpUrl::parse(url)?;
    let payload = serde_json::to_vec(body)?;
    let mut stream = TcpStream::connect((url.host.as_str(), url.port))?;
    stream.set_read_timeout(Some(Duration::from_secs(120)))?;
    stream.set_write_timeout(Some(Duration::from_secs(30)))?;
    let request = format!(
        "POST {} HTTP/1.1\r\nHost: {}\r\nContent-Type: application/json\r\nContent-Length: {}\r\nConnection: close\r\n\r\n",
        url.path,
        url.host,
        payload.len()
    );
    stream.write_all(request.as_bytes())?;
    stream.write_all(&payload)?;
    let mut response = Vec::new();
    stream.read_to_end(&mut response)?;
    parse_response(&response)
}

struct HttpUrl {
    host: String,
    port: u16,
    path: String,
}

impl HttpUrl {
    fn parse(raw: &str) -> Result<Self> {
        let rest = raw
            .strip_prefix("http://")
            .ok_or_else(|| EtterError::new("La IA local requiere una URL http://"))?;
        let (authority, path) = match rest.split_once('/') {
            Some((authority, path)) => (authority, format!("/{path}")),
            None => (rest, "/".to_string()),
        };
        let (host, port) = match authority.rsplit_once(':') {
            Some((host, port)) => (
                host.to_string(),
                port.parse::<u16>()
                    .map_err(|_| EtterError::new("Puerto HTTP inválido"))?,
            ),
            None => (authority.to_string(), 80),
        };
        if host != "127.0.0.1" && host != "localhost" {
            return Err(EtterError::new(
                "La IA local solo admite 127.0.0.1 o localhost",
            ));
        }
        Ok(Self { host, port, path })
    }
}

fn parse_response(response: &[u8]) -> Result<Value> {
    let header_end = response
        .windows(4)
        .position(|window| window == b"\r\n\r\n")
        .ok_or_else(|| EtterError::new("Respuesta HTTP incompleta"))?;
    let headers = String::from_utf8_lossy(&response[..header_end]);
    let mut lines = headers.lines();
    let status = lines.next().unwrap_or_default();
    if !status.contains(" 200 ") && !status.ends_with(" 200") {
        return Err(EtterError::new(format!("Error HTTP: {status}")));
    }
    let chunked = lines.any(|line| {
        line.eq_ignore_ascii_case("transfer-encoding: chunked")
            || line.eq_ignore_ascii_case("transfer-encoding: chunked ")
    });
    let body = &response[header_end + 4..];
    let decoded;
    let body = if chunked {
        decoded = decode_chunked(body)?;
        decoded.as_slice()
    } else {
        body
    };
    if body.is_empty() {
        return Ok(Value::Null);
    }
    Ok(serde_json::from_slice(body)?)
}

fn decode_chunked(mut input: &[u8]) -> Result<Vec<u8>> {
    let mut output = Vec::new();
    loop {
        let line_end = input
            .windows(2)
            .position(|window| window == b"\r\n")
            .ok_or_else(|| EtterError::new("Chunk HTTP incompleto"))?;
        let size_text = String::from_utf8_lossy(&input[..line_end]);
        let size = usize::from_str_radix(size_text.split(';').next().unwrap_or("0").trim(), 16)
            .map_err(|_| EtterError::new("Tamaño de chunk HTTP inválido"))?;
        input = &input[line_end + 2..];
        if size == 0 {
            return Ok(output);
        }
        if input.len() < size + 2 {
            return Err(EtterError::new("Chunk HTTP truncado"));
        }
        output.extend_from_slice(&input[..size]);
        input = &input[size + 2..];
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn parses_loopback_urls() {
        let url = HttpUrl::parse("http://127.0.0.1:11434/api/chat").unwrap();
        assert_eq!(url.host, "127.0.0.1");
        assert_eq!(url.port, 11434);
        assert_eq!(url.path, "/api/chat");
        assert!(HttpUrl::parse("https://127.0.0.1:11434").is_err());
        assert!(HttpUrl::parse("http://example.com").is_err());
    }

    #[test]
    fn decodes_chunked_json() {
        let response =
            b"HTTP/1.1 200 OK\r\nTransfer-Encoding: chunked\r\n\r\n7\r\n{\"a\":1}\r\n0\r\n\r\n";
        let value = parse_response(response).unwrap();
        assert_eq!(value["a"], 1);
    }
}
