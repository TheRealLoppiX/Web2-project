package br.edu.ifsertaope.assistencia.comprovante;

import java.util.List;

import org.springframework.http.MediaType;

/**
 * Padrão Bridge – lado da <b>implementação</b>.
 * <p>
 * Define as operações primitivas de formatação. Cada formato (texto, HTML…) sabe desenhar um título, uma seção e um
 * campo, mas não sabe nada sobre ordens de serviço. Os comprovantes ({@link Comprovante}) usam estas operações sem
 * conhecer o formato concreto, então tipos de comprovante e formatos variam de forma independente.
 */
public interface FormatoComprovante {

    MediaType tipoConteudo();

    String secao(String titulo);

    String campo(String rotulo, String valor);

    String paragrafo(String texto);

    String documento(String titulo, List<String> corpo);
}
