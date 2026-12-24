import { useEffect, useState } from 'react';
import { useParams, Link } from 'react-router-dom';
import { Button, Stack, Alert, CircularProgress } from '@mui/material';
import logo from '../assets/brand/farias_tech.svg';
import { api, erro, brl } from '../api';
import './documento.css';

const servicos = { TROCA_LED: 'Troca de LED', PLACA: 'Conserto de placa', SOFTWARE: 'Atualização de software', OUTRO: 'Outro serviço' };
const vazio = '________________';
const Campo = ({ r, v }) => <span className="campo"><b>{r}:</b> {v || vazio}</span>;

export default function Documento() {
  const { id } = useParams();
  const [d, setD] = useState();
  const [msg, setMsg] = useState('');
  useEffect(() => {
    (async () => {
      const o = (await api.get(`/orcamentos/${id}`)).data;
      const c = (await api.get(`/clientes/${o.clienteId}`)).data;
      const os = await api.get(`/orcamentos/${id}/os`).then((r) => r.data).catch(() => ({}));
      setD({ o, c, os });
    })().catch((e) => setMsg(erro(e)));
  }, [id]);
  if (msg) return <Alert severity="error">{msg}</Alert>;
  if (!d) return <CircularProgress />;
  const { o, c, os } = d;
  const entrada = os.entrada?.split('-').reverse().join('/') || '___/___/20___';
  const equipamento = [o.tipoAparelho, o.marca, o.modelo].filter(Boolean).join(' ');
  const endereco = [c.endereco, c.bairro, c.cidade, c.estado].filter(Boolean).join(', ');
  const itens = [servicos[o.tipoServico] || o.tipoServico, ...o.pecas.map((p) => `${p.quantidade}× ${p.nome}`)].join(', ');

  return (
    <>
      <Stack direction="row" spacing={1} className="acoes" sx={{ mb: 2 }}>
        <Button component={Link} to="/orcamentos">Voltar</Button>
        <Button variant="contained" onClick={() => window.print()}>Imprimir ou salvar em PDF</Button>
      </Stack>
      <article className="folha">
        <header>
          <img src={logo} alt="FariasTech" />
          <div>
            <h1>Termo de autorização, recebimento e retirada de equipamento</h1>
            <p>Sob direção e funcionamento de: Cledson Silva Farias e Kauan Caio de Arruda Farias<br />
              Telefone/WhatsApp: (75) 98144-6852<br />Rua 13, nº 103, Campo Alegre II, Boa Vista do Tupim - BA</p>
          </div>
        </header>
        <p><Campo r="OS nº" v={os.numero} /><Campo r="Orçamento" v={o.numero} /><Campo r="Data de entrada" v={entrada} /></p>
        <h2>1. Dados do cliente</h2>
        <p><Campo r="Nome" v={c.nome} /><Campo r="CPF/RG" v={c.cpf} /><Campo r="Telefone/WhatsApp" v={c.telefone} /><Campo r="Endereço" v={endereco} /></p>
        <h2>2. Dados do equipamento</h2>
        <p><Campo r="Equipamento" v={equipamento} /><Campo r="Nº de série/IMEI" v={o.numeroSerie} /><Campo r="Acessórios" v={os.acessorios} /><Campo r="Estado físico" v={os.estado_fisico} /><Campo r="Defeito relatado" v={o.defeitoRelatado} /></p>
        <h2>3. Condições gerais e autorização</h2>
        <p>Pelo presente termo, o(a) CLIENTE acima identificado(a) autoriza a FariasTech a realizar a abertura, análise técnica, diagnóstico e, mediante aprovação do orçamento, o reparo do equipamento descrito, declarando estar ciente e de acordo com as seguintes condições:</p>
        <ol>
          <li><b>Orçamento e Aprovação:</b> Nenhum serviço pago será executado sem prévia comunicação e aprovação do orçamento pelo(a) cliente (presencialmente ou via WhatsApp). Caso o orçamento seja recusado, o equipamento será devolvido nas condições em que deu entrada, podendo haver cobrança de taxa de análise/orçamento caso previamente acordada.</li>
          <li><b>Dados e Informações:</b> A FariasTech não se responsabiliza por eventual perda de dados, arquivos, fotos, aplicativos ou configurações durante o processo de diagnóstico, formatação ou atualização de software. Recomenda-se que o(a) cliente realize backup prévio antes da entrega.</li>
          <li><b>Prazo de Retirada e Abandono:</b> Após a comunicação de que o equipamento está pronto (ou com orçamento recusado), o(a) cliente terá o prazo de 30 (trinta) dias corridos para retirá-lo. Decorridos 90 (noventa) dias sem retirada e sem manifestação do(a) cliente, o aparelho será considerado abandonado nos termos da legislação civil vigente, podendo a FariasTech dar-lhe a destinação que julgar adequada (descarte ecológico, aproveitamento de peças ou venda para cobertura de custos de armazenamento e mão de obra).</li>
          <li><b>Garantia:</b> Os serviços prestados e as peças substituídas possuem garantia legal de 90 (noventa) dias, contados a partir da data de retirada do equipamento, exclusivamente para o defeito reparado e peças trocadas, desde que o lacre de segurança da assistência não esteja rompido. A garantia não cobre danos causados por mau uso, quedas, líquidos, descargas elétricas/oscilações de energia ou abertura por terceiros.</li>
          <li><b>Retirada por Terceiros:</b> A entrega do equipamento será feita apenas mediante apresentação deste termo (canhoto) ou documento de identificação com foto. Caso a retirada seja feita por terceiro, será necessária autorização prévia do(a) cliente via mensagem ou documento assinado.</li>
        </ol>
        <h2>4. Registro de orçamento e retirada</h2>
        <p><Campo r="Serviço/peças" v={itens} /><Campo r="Valor total" v={brl(o.valorTotal)} /><Campo r="Forma de pagamento" /><Campo r="Data da retirada" v="___/___/20___" /></p>
        <p>Declaro que testei (ou optei por não testar no ato) o equipamento na retirada, recebendo-o em perfeito estado de conservação externa e com os acessórios registrados na entrada.</p>
        <div className="assinaturas"><span>Assinatura do(a) cliente (entrada)</span><span>Assinatura do(a) cliente (retirada)</span><span>FariasTech</span></div>
        <section className="canhoto">
          <h2>Canhoto do cliente: FariasTech, (75) 98144-6852</h2>
          <p><Campo r="OS nº" v={os.numero} /><Campo r="Entrada" v={entrada} /><Campo r="Cliente" v={c.nome} /><Campo r="Equipamento" v={equipamento} /><Campo r="Acessórios" v={os.acessorios} /><Campo r="Valor" v={brl(o.valorTotal)} /></p>
          <p>Apresente este comprovante para retirar seu aparelho.</p>
        </section>
      </article>
    </>
  );
}
