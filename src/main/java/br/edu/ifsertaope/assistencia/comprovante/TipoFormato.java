package br.edu.ifsertaope.assistencia.comprovante;

public enum TipoFormato {

    TEXTO(new FormatoTexto()),
    HTML(new FormatoHtml());

    private final FormatoComprovante implementacao;

    TipoFormato(FormatoComprovante implementacao) {
        this.implementacao = implementacao;
    }

    public FormatoComprovante implementacao() {
        return implementacao;
    }
}
