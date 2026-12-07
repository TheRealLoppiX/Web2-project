package br.edu.ifsertaope.assistencia.comprovante;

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
