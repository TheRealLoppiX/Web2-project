package br.edu.ifsertaope.assistencia.comprovante;

import java.util.List;

public interface FormatoComprovante {

    String tipoConteudo();

    String secao(String titulo);

    String campo(String rotulo, String valor);

    String paragrafo(String texto);

    String documento(String titulo, List<String> corpo);
}
