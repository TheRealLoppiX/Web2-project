package br.edu.ifsertaope.assistencia.comprovante;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.MediaType;

/** Implementação concreta do Bridge: comprovante em texto puro, pronto para impressora térmica ou terminal. */
public class FormatoTexto implements FormatoComprovante {

    private static final MediaType TEXTO_UTF8 = new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8);

    @Override
    public MediaType tipoConteudo() {
        return TEXTO_UTF8;
    }

    @Override
    public String secao(String titulo) {
        return "\n" + titulo + "\n" + "-".repeat(titulo.length()) + "\n";
    }

    @Override
    public String campo(String rotulo, String valor) {
        return rotulo + ": " + valor + "\n";
    }

    @Override
    public String paragrafo(String texto) {
        return "\n" + texto + "\n";
    }

    @Override
    public String documento(String titulo, List<String> corpo) {
        String cabecalho = titulo.toUpperCase();
        return cabecalho + "\n" + "=".repeat(cabecalho.length()) + "\n" + String.join("", corpo);
    }
}
