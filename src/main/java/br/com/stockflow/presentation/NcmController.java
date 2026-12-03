package br.com.stockflow.presentation;

import br.com.stockflow.application.DTOs.NcmResponse;
import br.com.stockflow.application.services.NcmService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ncm")
@SecurityRequirement(name = "bearerAuth")
public class NcmController {

    @Autowired
    private NcmService ncmService;

    @GetMapping("/{codigo}")
    public NcmResponse consultar(@PathVariable String codigo) {
        return ncmService.consultar(codigo);
    }

    @GetMapping("/pesquisa")
    public List<NcmResponse> pesquisar(@RequestParam String termo) {
        return ncmService.pesquisar(termo);
    }
}
