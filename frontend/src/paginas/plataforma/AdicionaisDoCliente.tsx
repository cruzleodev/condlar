import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { api, dados } from '../../api/cliente'
import type { AdicionalDoCondominio } from '../../api/tipos'
import { BotaoDeIcone } from '../../componentes/BotaoDeIcone'
import { Tabela } from '../../componentes/Tabela'
import { Carregando, Etiqueta, MensagemDeErro } from '../../componentes/ui'
import { moeda } from '../../util/formato'

/**
 * Os adicionais do cliente (ex.: WhatsApp): o administrador contrata ou cancela. O preço, na periodicidade do plano
 * base, entra somado na fatura da assinatura ("Completo + WhatsApp").
 */
export function AdicionaisDoCliente({ condominioId }: { condominioId: string }) {
  const cache = useQueryClient()
  const chave = ['plataforma', 'condominios', condominioId, 'adicionais']
  const adicionais = useQuery({
    queryKey: chave,
    queryFn: async () => dados(await api.GET('/api/plataforma/condominios/{id}/adicionais', { params: { path: { id: condominioId } } })),
  })
  const definir = useMutation({
    mutationFn: async ({ codigo, contratado }: { codigo: string; contratado: boolean }) =>
      dados(await api.PUT('/api/plataforma/condominios/{id}/adicionais/{codigo}', {
        params: { path: { id: condominioId, codigo } }, body: { contratado },
      })),
    onSuccess: (lista) => {
      cache.setQueryData(chave, lista)
      // A assinatura do cliente e o histórico mudam junto (o nome e o preço do plano, o registro do adicional).
      cache.invalidateQueries({ queryKey: ['plataforma', 'condominio', condominioId] })
      cache.invalidateQueries({ queryKey: ['plataforma', 'historico', condominioId] })
    },
  })
  return (
    <section>
      <h2 className="mb-1 text-sm font-semibold uppercase text-slate-500">Adicionais</h2>
      <p className="mb-2 text-sm text-slate-600">Contratado, o preço entra somado na fatura da assinatura, na periodicidade do plano.</p>
      {adicionais.isPending ? <Carregando /> : adicionais.isError ? <MensagemDeErro erro={adicionais.error} /> : (
        <Tabela<AdicionalDoCondominio>
          linhas={adicionais.data}
          chave={(a) => a.codigo ?? ''}
          vazio="Nenhum adicional à venda."
          colunas={[
            {
              titulo: 'Adicional',
              valor: (a) => (
                <span>
                  <span className="block font-medium">{a.nome}</span>
                  <span className="block text-xs text-slate-500">{a.descricao}</span>
                </span>
              ),
            },
            { titulo: 'Preço', valor: (a) => (a.preco != null ? moeda(a.preco) : 'Sem preço definido'), direita: true },
            { titulo: 'Situação', valor: (a) => (a.contratado ? <Etiqueta cor="verde">Contratado</Etiqueta> : <Etiqueta>Não contratado</Etiqueta>) },
            {
              titulo: 'Ações', direita: true,
              valor: (a) => a.contratado ? (
                <BotaoDeIcone icone="cancelar" rotulo={`Cancelar o ${a.nome}`} perigo disabled={definir.isPending} onClick={() => {
                  if (window.confirm(`Cancelar o ${a.nome}? Ele para de funcionar no condomínio e sai das próximas faturas.`)) {
                    definir.mutate({ codigo: a.codigo ?? '', contratado: false })
                  }
                }} />
              ) : (
                <BotaoDeIcone icone="adicionar" rotulo={`Contratar o ${a.nome}`} disabled={definir.isPending}
                  onClick={() => definir.mutate({ codigo: a.codigo ?? '', contratado: true })} />
              ),
            },
          ]}
        />
      )}
      <MensagemDeErro erro={definir.error} />
    </section>
  )
}
