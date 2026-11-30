package br.edu.ifsertaope.assistencia.comprovante;

/** Tipos de comprovante aceitos pela API; cada um cria a abstração refinada ligada ao formato escolhido. */
public enum TipoComprovante {

    ABERTURA {
        @Override
        public Comprovante criar(FormatoComprovante formato) {
            return new ComprovanteAbertura(formato);
        }
    },

    ORCAMENTO {
        @Override
        public Comprovante criar(FormatoComprovante formato) {
            return new ComprovanteOrcamento(formato);
        }
    },

    ENTREGA {
        @Override
        public Comprovante criar(FormatoComprovante formato) {
            return new ComprovanteEntrega(formato);
        }
    };

    public abstract Comprovante criar(FormatoComprovante formato);
}
