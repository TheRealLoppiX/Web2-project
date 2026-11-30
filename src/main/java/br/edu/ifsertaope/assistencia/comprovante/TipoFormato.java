package br.edu.ifsertaope.assistencia.comprovante;

/** Formatos de saída aceitos pela API; cada um aponta para a implementação concreta do Bridge. */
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
