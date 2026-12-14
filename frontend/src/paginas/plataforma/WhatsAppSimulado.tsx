import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState, type FormEvent } from 'react'
import { api, dados } from '../../api/cliente'
import type { MensagemSimulada } from '../../api/tipos'
import { BotaoComIcone } from '../../componentes/BotaoComIcone'
import { Botao, Campo, Cartao, MensagemDeErro } from '../../componentes/ui'
import { dataHora } from '../../util/formato'

const ATALHOS = ['Oi', '1', '2', '3', '4', 'SAIR', 'VOLTAR']

/**
 * Tela de testes do WhatsApp simulado (só aparece com o WhatsApp em modo simulado, no desenvolvimento): escreva como
 * se fosse o celular de um morador e veja a resposta do Condomix e os avisos que chegaram para ele. Nada sai de verdade.
 */
export function WhatsAppSimulado() {
  const cache = useQueryClient()
  const [celular, setCelular] = useState('')
  const [texto, setTexto] = useState('')
  const numero = celular.replace(/\D/g, '')
  const simulador = useQuery({
    queryKey: ['plataforma', 'whatsapp'],
    queryFn: async () => dados(await api.GET('/api/plataforma/whatsapp/simulador')),
    retry: false,
  })
  const conversa = useQuery({
    queryKey: ['plataforma', 'whatsapp', numero],
    queryFn: async () => dados(await api.GET('/api/plataforma/whatsapp/simulador/{telefone}', { params: { path: { telefone: numero } } })),
    enabled: numero.length >= 10,
    refetchInterval: 5000, // os avisos saem de tempos em tempos
  })
  const escrever = useMutation({
    mutationFn: async (mensagem: string) => dados(await api.POST('/api/plataforma/whatsapp/simulador/{telefone}', {
      params: { path: { telefone: numero } }, body: { texto: mensagem },
    })),
    onSuccess: (lista) => {
      cache.setQueryData(['plataforma', 'whatsapp', numero], lista)
      cache.invalidateQueries({ queryKey: ['plataforma', 'whatsapp'], exact: true })
      setTexto('')
    },
  })
  // Sem o modo simulado, o endereço não existe: a tela não aparece.
  if (simulador.isPending || simulador.isError) return null

  function enviar(e: FormEvent) {
    e.preventDefault()
    if (texto.trim()) escrever.mutate(texto.trim())
  }

  return (
    <Cartao titulo="WhatsApp simulado (testes)">
      <p className="mb-3 text-sm text-slate-600">
        Nada sai de verdade. Escreva como se fosse o celular de um morador (o mesmo do cadastro dele) e veja a resposta do
        Condomix e os avisos que chegaram para ele.
      </p>
      <div className="grid gap-3 md:grid-cols-[18rem_1fr]">
        <div className="space-y-2">
          <Campo rotulo="Celular do morador" inputMode="tel" placeholder="(11) 98888-7777" value={celular}
            onChange={(e) => setCelular(e.target.value)} />
          {(simulador.data.telefones ?? []).length > 0 && (
            <div className="text-sm">
              <p className="mb-1 text-slate-500">Conversas recentes</p>
              <div className="flex flex-wrap gap-2">
                {(simulador.data.telefones ?? []).map((t) => (
                  <button key={t} type="button" onClick={() => setCelular(t)}
                    className={`rounded-full px-3 py-1 ring-1 ${t === numero ? 'bg-marca-700 text-white ring-marca-700' : 'bg-white text-slate-700 ring-slate-300'}`}>
                    +{t}
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
        <div className="flex min-w-0 flex-col rounded-2xl bg-[#efeae2] p-3">
          <ol className="max-h-96 flex-1 space-y-2 overflow-y-auto" aria-label="Conversa">
            {numero.length < 10 ? <li className="text-center text-sm text-slate-500">Escolha o celular para ver a conversa.</li>
              : (conversa.data ?? []).length === 0 ? <li className="text-center text-sm text-slate-500">Nenhuma mensagem ainda.</li>
              : (conversa.data ?? []).map((m, i) => <Balao key={i} mensagem={m} />)}
          </ol>
          <form onSubmit={enviar} className="mt-3 flex gap-2">
            <input aria-label="Mensagem" value={texto} onChange={(e) => setTexto(e.target.value)} disabled={numero.length < 10}
              placeholder="Escreva como o morador" maxLength={1000}
              className="min-h-11 min-w-0 flex-1 rounded-xl border border-slate-300 bg-white px-3 outline-none focus:border-marca-600" />
            <Botao type="submit" carregando={escrever.isPending} disabled={numero.length < 10 || !texto.trim()}>Enviar</Botao>
          </form>
          <div className="mt-2 flex flex-wrap gap-2">
            {ATALHOS.map((a) => (
              <BotaoComIcone key={a} icone="abrir" disabled={numero.length < 10 || escrever.isPending} onClick={() => escrever.mutate(a)}>
                {a}
              </BotaoComIcone>
            ))}
          </div>
          <MensagemDeErro erro={escrever.error ?? conversa.error} />
        </div>
      </div>
    </Cartao>
  )
}

function Balao({ mensagem: m }: { mensagem: MensagemSimulada }) {
  const doCondomix = !!m.doCondomix
  return (
    <li className={`flex ${doCondomix ? 'justify-start' : 'justify-end'}`}>
      <div className={`max-w-[85%] rounded-xl px-3 py-2 text-sm shadow-sm ${doCondomix ? 'bg-white text-slate-800' : 'bg-[#d9fdd3] text-slate-900'}`}>
        {m.tipo === 'AVISO' && <p className="mb-1 text-xs font-semibold uppercase text-marca-700">Aviso</p>}
        {m.tipo === 'DOCUMENTO' && <p className="mb-1 text-xs font-semibold uppercase text-marca-700">Arquivo</p>}
        <p className="whitespace-pre-wrap break-words">{m.texto}</p>
        <p className="mt-1 text-right text-[11px] text-slate-500">{dataHora(m.momento)}</p>
      </div>
    </li>
  )
}
