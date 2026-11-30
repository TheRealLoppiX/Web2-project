package br.edu.ifsertaope.assistencia.comprovante;

import java.util.ArrayList;
import java.util.List;

import br.edu.ifsertaope.assistencia.exception.RegraNegocioException;
import br.edu.ifsertaope.assistencia.model.OrdemServico;
import br.edu.ifsertaope.assistencia.model.StatusOrdemServico;
import br.edu.ifsertaope.assistencia.model.Tecnico;

/** Abstração refinada: termo de entrega assinado pelo cliente ao retirar o equipamento. */
public class ComprovanteEntrega extends Comprovante {

    public ComprovanteEntrega(FormatoComprovante formato) {
        super(formato);
    }

    @Override
    protected String titulo() {
        return "Comprovante de entrega";
    }

    @Override
    protected void validar(OrdemServico ordemServico) {
        if (ordemServico.getStatus() != StatusOrdemServico.ENTREGUE) {
            throw new RegraNegocioException(
                    "O comprovante de entrega só pode ser emitido para OS com status ENTREGUE.");
        }
    }

    @Override
    protected List<String> detalhes(OrdemServico ordemServico) {
        List<String> detalhes = new ArrayList<>();
        detalhes.add(formato.secao("Serviço executado"));
        if (ordemServico.getDescricaoServicos() != null) {
            detalhes.add(formato.campo("Serviços", ordemServico.getDescricaoServicos()));
        }
        Tecnico tecnico = ordemServico.getTecnico();
        if (tecnico != null) {
            detalhes.add(formato.campo("Técnico responsável", tecnico.getNome()));
        }
        detalhes.add(formato.campo("Valor total", moeda(ordemServico.getValorTotal())));
        detalhes.add(formato.campo("Concluída em", dataHora(ordemServico.getDataConclusao())));
        detalhes.add(formato.campo("Entregue em", dataHora(ordemServico.getDataEntrega())));
        detalhes.add(formato.paragrafo("Declaro que recebi o equipamento acima descrito."));
        detalhes.add(formato.paragrafo("Assinatura do cliente: ______________________________"));
        return detalhes;
    }
}
