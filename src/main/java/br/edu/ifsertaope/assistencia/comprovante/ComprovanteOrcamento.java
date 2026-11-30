package br.edu.ifsertaope.assistencia.comprovante;

import java.util.ArrayList;
import java.util.List;

import br.edu.ifsertaope.assistencia.exception.RegraNegocioException;
import br.edu.ifsertaope.assistencia.model.OrdemServico;

/** Abstração refinada: orçamento com o laudo técnico e o valor, para o cliente aprovar. */
public class ComprovanteOrcamento extends Comprovante {

    public ComprovanteOrcamento(FormatoComprovante formato) {
        super(formato);
    }

    @Override
    protected String titulo() {
        return "Orçamento";
    }

    @Override
    protected void validar(OrdemServico ordemServico) {
        if (ordemServico.getLaudoTecnico() == null || ordemServico.getValorTotal() == null) {
            throw new RegraNegocioException(
                    "Para emitir o orçamento, a OS precisa ter laudo técnico e valor total preenchidos.");
        }
    }

    @Override
    protected List<String> detalhes(OrdemServico ordemServico) {
        List<String> detalhes = new ArrayList<>();
        detalhes.add(formato.secao("Orçamento"));
        detalhes.add(formato.campo("Defeito relatado", ordemServico.getDescricaoDefeito()));
        detalhes.add(formato.campo("Laudo técnico", ordemServico.getLaudoTecnico()));
        if (ordemServico.getDescricaoServicos() != null) {
            detalhes.add(formato.campo("Serviços", ordemServico.getDescricaoServicos()));
        }
        detalhes.add(formato.campo("Valor total", moeda(ordemServico.getValorTotal())));
        detalhes.add(formato.campo("Status", ordemServico.getStatus().name()));
        return detalhes;
    }
}
