package br.edu.ifsertaope.assistencia.comprovante;

import java.util.List;

public class FormatoTexto implements FormatoComprovante {

    @Override
    public String tipoConteudo() {
        return "text/plain;charset=UTF-8";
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
