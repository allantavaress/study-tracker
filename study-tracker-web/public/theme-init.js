// Aplica o tema antes de renderizar (evita piscar): preferencia salva ou, na primeira visita, a do sistema.
// Arquivo separado (e nao <script> embutido) para a politica de seguranca (CSP) poder proibir scripts inline.
try {
  var saved = localStorage.getItem('theme')
  var prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches
  if (saved === 'dark' || (!saved && prefersDark)) {
    document.documentElement.classList.add('dark')
  }
} catch {
  // localStorage indisponivel: segue o tema do sistema
}
