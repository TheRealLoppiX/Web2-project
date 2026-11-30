package br.edu.ifsertaope.assistencia.comprovante;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.http.MediaType;

/** Implementação concreta do Bridge: comprovante em página HTML, pronto para abrir no navegador e imprimir. */
public class FormatoHtml implements FormatoComprovante {

    private static final MediaType HTML_UTF8 = new MediaType(MediaType.TEXT_HTML, StandardCharsets.UTF_8);

    @Override
    public MediaType tipoConteudo() {
        return HTML_UTF8;
    }

    @Override
    public String secao(String titulo) {
        return "<h2>" + escapar(titulo) + "</h2>\n";
    }

    @Override
    public String campo(String rotulo, String valor) {
        return "<p><strong>" + escapar(rotulo) + ":</strong> " + escapar(valor) + "</p>\n";
    }

    @Override
    public String paragrafo(String texto) {
        return "<p>" + escapar(texto) + "</p>\n";
    }

    @Override
    public String documento(String titulo, List<String> corpo) {
        String tituloSeguro = escapar(titulo);
        return "<!DOCTYPE html>\n"
                + "<html lang=\"pt-BR\">\n"
                + "<head>\n"
                + "<meta charset=\"UTF-8\">\n"
                + "<title>" + tituloSeguro + "</title>\n"
                + "<style>body{font-family:sans-serif;max-width:640px;margin:2rem auto;padding:0 1rem}"
                + "h2{border-bottom:1px solid #ccc;padding-bottom:.25rem}</style>\n"
                + "</head>\n"
                + "<body>\n"
                + "<h1>" + tituloSeguro + "</h1>\n"
                + String.join("", corpo)
                + "</body>\n"
                + "</html>\n";
    }

    static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder saida = new StringBuilder(texto.length());
        for (char c : texto.toCharArray()) {
            switch (c) {
                case '&' -> saida.append("&amp;");
                case '<' -> saida.append("&lt;");
                case '>' -> saida.append("&gt;");
                case '"' -> saida.append("&quot;");
                case '\'' -> saida.append("&#39;");
                default -> saida.append(c);
            }
        }
        return saida.toString();
    }
}
