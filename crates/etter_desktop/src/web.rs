use std::collections::HashMap;
use std::io::{BufRead, BufReader, Read, Write};
use std::net::{TcpListener, TcpStream};
use std::sync::{Arc, Mutex};
use std::time::{SystemTime, UNIX_EPOCH};

use etter_core::{Agent, EtterError, Result};
use serde_json::{json, Value};

const INDEX: &str = include_str!("../../../desktop/assets/index.html");
const APP_JS: &str = include_str!("../../../desktop/assets/app.js");
const STYLES: &str = include_str!("../../../desktop/assets/styles.css");
const AVATAR_JS: &str = include_str!("../../../desktop/assets/avatar.js");

pub fn start(agent: Agent) -> Result<String> {
    let listener = TcpListener::bind(("127.0.0.1", 0))?;
    let address = listener.local_addr()?;
    let token = session_token();
    let agent = Arc::new(Mutex::new(agent));
    let server_token = token.clone();
    std::thread::spawn(move || {
        for stream in listener.incoming() {
            let Ok(stream) = stream else {
                continue;
            };
            let agent = Arc::clone(&agent);
            let token = server_token.clone();
            std::thread::spawn(move || {
                let _ = handle_connection(stream, agent, &token);
            });
        }
    });
    Ok(format!("http://{address}/#token={token}"))
}

fn handle_connection(mut stream: TcpStream, agent: Arc<Mutex<Agent>>, token: &str) -> Result<()> {
    let request = read_request(&stream)?;
    let response = route(&request, agent, token);
    write_response(&mut stream, response)
}

struct Request {
    method: String,
    path: String,
    headers: HashMap<String, String>,
    body: Vec<u8>,
}

fn read_request(stream: &TcpStream) -> Result<Request> {
    let mut reader = BufReader::new(stream.try_clone()?);
    let mut request_line = String::new();
    reader.read_line(&mut request_line)?;
    let mut parts = request_line.split_whitespace();
    let method = parts.next().unwrap_or_default().to_string();
    let path = parts.next().unwrap_or_default().to_string();
    let mut headers = HashMap::new();
    let mut content_length = 0usize;
    loop {
        let mut line = String::new();
        reader.read_line(&mut line)?;
        if line == "\r\n" || line == "\n" || line.is_empty() {
            break;
        }
        if let Some((name, value)) = line.split_once(':') {
            let value = value.trim().to_string();
            if name.eq_ignore_ascii_case("content-length") {
                content_length = value
                    .parse()
                    .map_err(|_| EtterError::new("Content-Length inválido"))?;
            }
            headers.insert(name.to_ascii_lowercase(), value);
        }
    }
    if content_length > 1_048_576 {
        return Err(EtterError::new("Cuerpo HTTP demasiado grande"));
    }
    let mut body = vec![0; content_length];
    reader.read_exact(&mut body)?;
    Ok(Request {
        method,
        path,
        headers,
        body,
    })
}

struct Response {
    status: u16,
    content_type: &'static str,
    body: Vec<u8>,
}

impl Response {
    fn new(status: u16, content_type: &'static str, body: impl Into<Vec<u8>>) -> Self {
        Self {
            status,
            content_type,
            body: body.into(),
        }
    }

    fn json(status: u16, value: Value) -> Self {
        Self::new(status, "application/json; charset=utf-8", value.to_string())
    }
}

fn route(request: &Request, agent: Arc<Mutex<Agent>>, token: &str) -> Response {
    if request.method == "GET" && request.path == "/" {
        return Response::new(200, "text/html; charset=utf-8", INDEX);
    }
    if request.method == "GET" && request.path == "/assets/app.js" {
        return Response::new(200, "text/javascript; charset=utf-8", APP_JS);
    }
    if request.method == "GET" && request.path == "/assets/styles.css" {
        return Response::new(200, "text/css; charset=utf-8", STYLES);
    }
    if request.method == "GET" && request.path == "/assets/avatar.js" {
        return Response::new(200, "text/javascript; charset=utf-8", AVATAR_JS);
    }
    if request.path.starts_with("/api/")
        && request.headers.get("x-etter-token").map(String::as_str) != Some(token)
    {
        return Response::json(403, json!({"error": "Token de sesión inválido"}));
    }
    match (request.method.as_str(), request.path.as_str()) {
        ("GET", "/api/status") => {
            let agent = match agent.lock() {
                Ok(agent) => agent,
                Err(_) => return Response::json(500, json!({"error": "Estado no disponible"})),
            };
            Response::json(
                200,
                json!({"tools": agent.tools().iter().map(|tool| &tool.name).collect::<Vec<_>>() }),
            )
        }
        ("POST", "/api/chat") => {
            let input = match serde_json::from_slice::<Value>(&request.body)
                .ok()
                .and_then(|value| {
                    value
                        .get("message")
                        .and_then(Value::as_str)
                        .map(str::to_string)
                }) {
                Some(input) if !input.trim().is_empty() => input,
                _ => return Response::json(400, json!({"error": "Mensaje vacío"})),
            };
            let mut agent = match agent.lock() {
                Ok(agent) => agent,
                Err(_) => return Response::json(500, json!({"error": "Agente no disponible"})),
            };
            match agent.chat(&input) {
                Ok(answer) => Response::json(200, json!({"answer": answer})),
                Err(error) => Response::json(500, json!({"error": error.to_string()})),
            }
        }
        _ => Response::json(404, json!({"error": "Ruta no encontrada"})),
    }
}

fn write_response(stream: &mut TcpStream, response: Response) -> Result<()> {
    let reason = match response.status {
        200 => "OK",
        400 => "Bad Request",
        403 => "Forbidden",
        404 => "Not Found",
        500 => "Internal Server Error",
        _ => "Error",
    };
    let header = format!(
        "HTTP/1.1 {} {}\r\nContent-Type: {}\r\nContent-Length: {}\r\nCache-Control: no-store\r\nX-Content-Type-Options: nosniff\r\nContent-Security-Policy: default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; connect-src 'self'; img-src 'self' data:\r\nConnection: close\r\n\r\n",
        response.status,
        reason,
        response.content_type,
        response.body.len()
    );
    stream.write_all(header.as_bytes())?;
    stream.write_all(&response.body)?;
    Ok(())
}

fn session_token() -> String {
    let mut bytes = [0u8; 32];
    let random = getrandom::getrandom(&mut bytes).is_ok();
    if !random {
        let nanos = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .unwrap_or_default()
            .as_nanos();
        let source = nanos.to_be_bytes();
        for (index, byte) in bytes.iter_mut().enumerate() {
            *byte = source[index % source.len()] ^ (index as u8).wrapping_mul(37);
        }
    }
    bytes.iter().map(|byte| format!("{byte:02x}")).collect()
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn token_is_hex_and_long() {
        let token = session_token();
        assert_eq!(token.len(), 64);
        assert!(token.chars().all(|character| character.is_ascii_hexdigit()));
    }
}
