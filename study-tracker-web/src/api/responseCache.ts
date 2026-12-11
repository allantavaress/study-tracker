/**
 * Últimas respostas por tela, só na memória desta aba. Ao voltar para uma tela, ela aparece na
 * hora com o que já tinha e se atualiza por trás, sem o "Carregando…" a cada troca de página.
 */
export const responseCache = new Map<string, unknown>()

/** Apaga o que ficou guardado (ao sair da conta ou trocar de usuário). */
export function clearApiCache(): void {
  responseCache.clear()
}
