package br.com.baozistore.controller;

import br.com.baozistore.model.Produto;
import br.com.baozistore.service.LojaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/produtos")
public class ProdutoController {
    private final LojaService service;
    public ProdutoController(LojaService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<Produto> criar(@Valid @RequestBody Produto produto) {
        Produto criado = service.criarProduto(produto);
        return ResponseEntity.created(URI.create("/produtos/" + criado.getId())).body(criado);
    }
    @GetMapping
    public List<Produto> listar() { return service.listarProdutos(); }
    @GetMapping("/{id}")
    public Produto buscar(@PathVariable Long id) { return service.buscarProduto(id); }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluirProduto(id);
        return ResponseEntity.noContent().build();
    }
}
