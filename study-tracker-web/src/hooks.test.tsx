import { render, screen } from '@testing-library/react'
import { describe, expect, it, vi } from 'vitest'
import { AppProvider } from './context/AppContext'
import { useApiData } from './hooks'

function Probe({ loader }: { loader: () => Promise<string> }) {
  const { data, loading } = useApiData(loader, [], 'probe')
  return <p>{`${data ?? 'vazio'}|${loading ? 'carregando' : 'pronto'}`}</p>
}

describe('useApiData com cacheKey', () => {
  it('ao voltar para a tela mostra a última resposta na hora e atualiza por trás', async () => {
    const first = render(
      <AppProvider>
        <Probe loader={() => Promise.resolve('v1')} />
      </AppProvider>,
    )
    expect(screen.getByText('vazio|carregando')).toBeInTheDocument()
    expect(await screen.findByText('v1|pronto')).toBeInTheDocument()
    first.unmount()

    let resolve!: (v: string) => void
    const loader = vi.fn(() => new Promise<string>((r) => (resolve = r)))
    render(
      <AppProvider>
        <Probe loader={loader} />
      </AppProvider>,
    )
    // Sem esperar a rede: já aparece o que tinha
    expect(screen.getByText('v1|carregando')).toBeInTheDocument()
    resolve('v2')
    expect(await screen.findByText('v2|pronto')).toBeInTheDocument()
  })
})
