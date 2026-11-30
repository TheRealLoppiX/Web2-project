package br.edu.ifsertaope.assistencia.comprovante;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.springframework.http.MediaType;

import br.edu.ifsertaope.assistencia.mapper.EquipamentoMapper;
import br.edu.ifsertaope.assistencia.model.Cliente;
import br.edu.ifsertaope.assistencia.model.Equipamento;
import br.edu.ifsertaope.assistencia.model.OrdemServico;

/**
 * Padrão Bridge – lado da <b>abstração</b>.
 * <p>
 * Decide <i>o que</i> o comprovante contém (cabeçalho comum e detalhes de cada tipo) e delega <i>como</i> isso é
 * desenhado à implementação {@link FormatoComprovante} que recebe no construtor. O campo {@code formato} é a ponte.
 */
public abstract class Comprovante {

    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    protected final FormatoComprovante formato;

    protected Comprovante(FormatoComprovante formato) {
        this.formato = Objects.requireNonNull(formato, "formato");
    }

    public final String gerar(OrdemServico ordemServico, LocalDateTime emissao) {
        validar(ordemServico);

        Equipamento equipamento = ordemServico.getEquipamento();
        Cliente cliente = equipamento.getCliente();

        List<String> corpo = new ArrayList<>();
        corpo.add(formato.campo("Ordem de serviço", "#" + ordemServico.getId()));
        corpo.add(formato.campo("Emitido em", dataHora(emissao)));
        corpo.add(formato.secao("Cliente"));
        corpo.add(formato.campo("Nome", cliente.getNome()));
        corpo.add(formato.campo("Telefone", cliente.getTelefone()));
        corpo.add(formato.secao("Equipamento"));
        corpo.add(formato.campo("Descrição", EquipamentoMapper.descrever(equipamento)));
        if (equipamento.getNumeroSerie() != null) {
            corpo.add(formato.campo("Número de série", equipamento.getNumeroSerie()));
        }
        corpo.addAll(detalhes(ordemServico));

        return formato.documento(titulo(), corpo);
    }

    public MediaType tipoConteudo() {
        return formato.tipoConteudo();
    }

    protected abstract String titulo();

    protected abstract List<String> detalhes(OrdemServico ordemServico);

    protected void validar(OrdemServico ordemServico) {
    }

    protected static String dataHora(LocalDateTime momento) {
        return momento == null ? "-" : momento.format(DATA_HORA);
    }

    protected static String moeda(BigDecimal valor) {
        return valor == null ? "-" : String.format(PT_BR, "R$ %,.2f", valor);
    }
}
