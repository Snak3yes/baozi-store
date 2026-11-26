package br.com.baozistore.controller;

import br.com.baozistore.dto.*;
import br.com.baozistore.service.LojaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {
    private final LojaService service;
    public PedidoController(LojaService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<PedidoResponse> criar(@Valid @RequestBody PedidoRequest pedido) {
        PedidoResponse criado = service.criarPedido(pedido);
        return ResponseEntity.created(URI.create("/pedidos/" + criado.id())).body(criado);
    }
    @GetMapping
    public List<PedidoResponse> listar() { return service.listarPedidos(); }
    @GetMapping("/{id}")
    public PedidoResponse buscar(@PathVariable Long id) { return service.buscarPedido(id); }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluirPedido(id);
        return ResponseEntity.noContent().build();
    }
}
