package br.edu.ifsertaope.assistencia.comprovante;

import org.springframework.http.MediaType;

public record ComprovanteEmitido(String conteudo, MediaType tipoConteudo) {
}
