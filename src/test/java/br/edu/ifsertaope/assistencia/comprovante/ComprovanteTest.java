package br.edu.ifsertaope.assistencia.comprovante;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.http.MediaType;

import br.edu.ifsertaope.assistencia.exception.RegraNegocioException;
import br.edu.ifsertaope.assistencia.model.Cliente;
import br.edu.ifsertaope.assistencia.model.Equipamento;
import br.edu.ifsertaope.assistencia.model.OrdemServico;
import br.edu.ifsertaope.assistencia.model.StatusOrdemServico;
import br.edu.ifsertaope.assistencia.model.Tecnico;
import br.edu.ifsertaope.assistencia.model.TipoEquipamento;

class ComprovanteTest {

    private static final LocalDateTime EMISSAO = LocalDateTime.of(2026, 11, 30, 18, 45);

    private OrdemServico ordemServico;

    @BeforeEach
    void configurar() {
        Cliente cliente = new Cliente();
        cliente.setNome("Maria da Silva");
        cliente.setTelefone("(87) 99999-0000");

        Equipamento equipamento = new Equipamento();
        equipamento.setCliente(cliente);
        equipamento.setTipo(TipoEquipamento.NOTEBOOK);
        equipamento.setMarca("Dell");
        equipamento.setModelo("Inspiron 15");
        equipamento.setNumeroSerie("BR-5CD1234XYZ");

        Tecnico tecnico = new Tecnico();
        tecnico.setNome("João Pereira");

        ordemServico = new OrdemServico();
        ordemServico.setId(7L);
        ordemServico.setEquipamento(equipamento);
        ordemServico.setTecnico(tecnico);
        ordemServico.setStatus(StatusOrdemServico.ENTREGUE);
        ordemServico.setDescricaoDefeito("Não liga");
        ordemServico.setLaudoTecnico("Cooler obstruído.");
        ordemServico.setDescricaoServicos("Limpeza interna.");
        ordemServico.setValorTotal(new BigDecimal("1500.00"));
        ordemServico.setDataAbertura(LocalDateTime.of(2026, 11, 9, 14, 30));
        ordemServico.setDataConclusao(LocalDateTime.of(2026, 11, 10, 9, 0));
        ordemServico.setDataEntrega(LocalDateTime.of(2026, 11, 11, 16, 15));
    }

    @Test
    void qualquerTipoFuncionaComQualquerFormato() {
        for (TipoComprovante tipo : TipoComprovante.values()) {
            for (TipoFormato formato : TipoFormato.values()) {
                Comprovante comprovante = tipo.criar(formato.implementacao());

                String conteudo = comprovante.gerar(ordemServico, EMISSAO);

                assertThat(conteudo).as("%s em %s", tipo, formato)
                        .contains("Maria da Silva", "NOTEBOOK Dell Inspiron 15", "#7", "30/11/2026 18:45");
                assertThat(comprovante.tipoConteudo()).isEqualTo(formato.implementacao().tipoConteudo());
            }
        }
    }

    @Test
    void formatoTextoDesenhaTituloECampos() {
        String conteudo = new ComprovanteEntrega(new FormatoTexto()).gerar(ordemServico, EMISSAO);

        assertThat(conteudo)
                .startsWith("COMPROVANTE DE ENTREGA\n======================\n")
                .contains("Técnico responsável: João Pereira\n")
                .contains("Valor total: R$ 1.500,00\n")
                .contains("Entregue em: 11/11/2026 16:15\n");
        assertThat(new FormatoTexto().tipoConteudo().isCompatibleWith(MediaType.TEXT_PLAIN)).isTrue();
    }

    @Test
    void formatoHtmlGeraPaginaEEscapaConteudo() {
        ordemServico.setDescricaoDefeito("<script>alert('x')</script> & tela");

        String conteudo = new ComprovanteAbertura(new FormatoHtml()).gerar(ordemServico, EMISSAO);

        assertThat(conteudo)
                .startsWith("<!DOCTYPE html>")
                .contains("<h1>Comprovante de abertura</h1>")
                .contains("<p><strong>Defeito relatado:</strong> "
                        + "&lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt; &amp; tela</p>")
                .doesNotContain("<script>");
        assertThat(new FormatoHtml().tipoConteudo().isCompatibleWith(MediaType.TEXT_HTML)).isTrue();
    }

    @Test
    void abstracaoNaoDependeDoFormatoConcreto() {
        List<String> chamadas = new ArrayList<>();
        FormatoComprovante formatoDeTeste = new FormatoComprovante() {
            @Override
            public MediaType tipoConteudo() {
                return MediaType.APPLICATION_JSON;
            }

            @Override
            public String secao(String titulo) {
                chamadas.add("secao:" + titulo);
                return "";
            }

            @Override
            public String campo(String rotulo, String valor) {
                chamadas.add("campo:" + rotulo);
                return "";
            }

            @Override
            public String paragrafo(String texto) {
                chamadas.add("paragrafo");
                return "";
            }

            @Override
            public String documento(String titulo, List<String> corpo) {
                chamadas.add("documento:" + titulo);
                return "ok";
            }
        };

        String conteudo = new ComprovanteOrcamento(formatoDeTeste).gerar(ordemServico, EMISSAO);

        assertThat(conteudo).isEqualTo("ok");
        assertThat(chamadas).contains("secao:Orçamento", "campo:Laudo técnico", "campo:Valor total",
                "documento:Orçamento");
    }

    @Test
    void orcamentoExigeLaudoEValor() {
        ordemServico.setValorTotal(null);
        Comprovante comprovante = new ComprovanteOrcamento(new FormatoTexto());

        assertThatThrownBy(() -> comprovante.gerar(ordemServico, EMISSAO))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("Para emitir o orçamento, a OS precisa ter laudo técnico e valor total preenchidos.");
    }

    @ParameterizedTest
    @EnumSource(value = StatusOrdemServico.class, names = "ENTREGUE", mode = EnumSource.Mode.EXCLUDE)
    void entregaExigeStatusEntregue(StatusOrdemServico status) {
        ordemServico.setStatus(status);
        Comprovante comprovante = new ComprovanteEntrega(new FormatoHtml());

        assertThatThrownBy(() -> comprovante.gerar(ordemServico, EMISSAO))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("O comprovante de entrega só pode ser emitido para OS com status ENTREGUE.");
    }

    @Test
    void camposOpcionaisAusentesNaoQuebramOComprovante() {
        ordemServico.setTecnico(null);
        ordemServico.getEquipamento().setNumeroSerie(null);
        ordemServico.setDescricaoServicos(null);

        String conteudo = new ComprovanteEntrega(new FormatoTexto()).gerar(ordemServico, EMISSAO);

        assertThat(conteudo).doesNotContain("Técnico responsável", "Número de série", "Serviços:");
    }
}
