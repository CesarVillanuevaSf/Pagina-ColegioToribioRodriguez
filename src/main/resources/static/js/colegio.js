"use strict";
// Interacciones no críticas: la aplicación sigue funcionando si JS está deshabilitado.
document.querySelectorAll("[data-nav-toggle]").forEach((button) => {
  const nav = document.getElementById(button.getAttribute("aria-controls"));
  if (!nav) return;
  button.parentElement.setAttribute("data-menu-activo", "");
  button.addEventListener("click", () => {
    const open = nav.getAttribute("data-open") !== "true";
    nav.setAttribute("data-open", String(open));
    button.setAttribute("aria-expanded", String(open));
    button.setAttribute("aria-label", open ? "Cerrar menú" : "Abrir menú");
  });
  nav.querySelectorAll("a").forEach((link) => link.addEventListener("click", () => {
    nav.setAttribute("data-open", "false");
    button.setAttribute("aria-expanded", "false");
    button.setAttribute("aria-label", "Abrir menú");
  }));
});
document.querySelectorAll("[data-password-toggle]").forEach((button) => {
  const field = document.getElementById("password");
  if (!field) return;
  button.addEventListener("click", () => {
    const shown = field.type === "password";
    field.type = shown ? "text" : "password";
    button.textContent = shown ? "Ocultar" : "Mostrar";
    button.setAttribute("aria-label", shown ? "Ocultar contraseña" : "Mostrar contraseña");
    button.setAttribute("aria-pressed", String(shown));
  });
});
