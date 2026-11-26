package br.com.baozistore.controller;

import br.com.baozistore.model.Cliente;
import br.com.baozistore.service.LojaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/clientes")
public class ClienteController {
    private final LojaService service;
    public ClienteController(LojaService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Cliente> criar(@Valid @RequestBody Cliente cliente) {
        Cliente criado = service.criarCliente(cliente);
        return ResponseEntity.created(URI.create("/clientes/" + criado.getId())).body(criado);
    }
    @GetMapping
    public List<Cliente> listar() { return service.listarClientes(); }
    @GetMapping("/{id}")
    public Cliente buscar(@PathVariable Long id) { return service.buscarCliente(id); }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluirCliente(id);
        return ResponseEntity.noContent().build();
    }
}
