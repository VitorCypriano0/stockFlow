package br.com.stockflow.application.ports;

import br.com.stockflow.application.dto.AlmoxarifeAutenticado;

/** Porta que entrega aos casos de uso quem está autenticado na requisição atual. */
public interface UsuarioLogadoPort {

    AlmoxarifeAutenticado obter();
}
