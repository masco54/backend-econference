package com.econference.utilitario.contrato;

/**
 * Envio síncrono de notificações por e-mail. Erros de envio são propagados ao chamador.
 */
public interface PortaNotificacaoEmail {

    void enviarConviteEquipe(String destinatario, String tokenBruto);

    void enviarInscricaoConfirmada(DadosInscricaoEmail dados);
}
