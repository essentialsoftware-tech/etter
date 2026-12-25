#[cfg(debug_assertions)]
fn main() {
    overcast_desktop::run()
}

#[cfg(not(debug_assertions))]
fn main() {
    overcast_desktop::run()
}
