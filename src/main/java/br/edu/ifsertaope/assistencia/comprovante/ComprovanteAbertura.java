package br.edu.ifsertaope.assistencia.comprovante;

import java.util.List;

import br.edu.ifsertaope.assistencia.model.OrdemServico;

/** Abstração refinada: comprovante entregue ao cliente quando o equipamento dá entrada na assistência. */
public class ComprovanteAbertura extends Comprovante {

    public ComprovanteAbertura(FormatoComprovante formato) {
        super(formato);
    }

    @Override
    protected String titulo() {
        return "Comprovante de abertura";
    }

    @Override
    protected List<String> detalhes(OrdemServico ordemServico) {
        return List.of(
                formato.secao("Atendimento"),
                formato.campo("Data de abertura", dataHora(ordemServico.getDataAbertura())),
                formato.campo("Defeito relatado", ordemServico.getDescricaoDefeito()),
                formato.paragrafo("Apresente este comprovante para retirar o equipamento."));
    }
}
