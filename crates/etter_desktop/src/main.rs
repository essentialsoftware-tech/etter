mod web;

use std::path::PathBuf;
use std::process::Command;

use etter_core::{Agent, AppConfig};

fn main() {
    if let Err(error) = run() {
        eprintln!("etter: {error}");
        std::process::exit(1);
    }
}

fn run() -> etter_core::Result<()> {
    let config_path = std::env::var_os("ETTER_CONFIG")
        .map(PathBuf::from)
        .or_else(|| {
            std::env::var_os("HOME").map(|home| PathBuf::from(home).join(".config/etter/mcp.json"))
        })
        .unwrap_or_else(|| PathBuf::from("mcp.json"));
    let config = AppConfig::load(&config_path)?;
    let agent = Agent::from_config(config)?;
    let url = web::start(agent)?;
    println!("Etter disponible en {url}");
    open_browser(&url);
    loop {
        std::thread::park();
    }
}

#[cfg(target_os = "macos")]
fn open_browser(url: &str) {
    let _ = Command::new("open").arg(url).spawn();
}

#[cfg(target_os = "windows")]
fn open_browser(url: &str) {
    let _ = Command::new("cmd").args(["/C", "start", "", url]).spawn();
}

#[cfg(all(unix, not(target_os = "macos")))]
fn open_browser(url: &str) {
    let _ = Command::new("xdg-open").arg(url).spawn();
}
