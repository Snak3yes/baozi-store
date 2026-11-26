package br.com.baozistore.service;

import br.com.baozistore.dto.*;
import br.com.baozistore.exception.*;
import br.com.baozistore.model.*;
import br.com.baozistore.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class LojaService {
    private final ClienteRepository clientes;
    private final ProdutoRepository produtos;
    private final PedidoRepository pedidos;

    public LojaService(ClienteRepository clientes, ProdutoRepository produtos, PedidoRepository pedidos) {
        this.clientes = clientes;
        this.produtos = produtos;
        this.pedidos = pedidos;
    }

    public List<Cliente> listarClientes() { return clientes.findAll(Sort.by("id")); }
    public Cliente buscarCliente(Long id) {
        return clientes.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Cliente", id));
    }
    @Transactional
    public Cliente criarCliente(Cliente cliente) { return clientes.save(cliente); }
    @Transactional
    public void excluirCliente(Long id) {
        Cliente cliente = buscarCliente(id);
        if (pedidos.existsByClienteId(id)) throw new ConflitoException("Exclua os pedidos do cliente antes de excluir o cadastro.");
        clientes.delete(cliente);
    }

    public List<Produto> listarProdutos() { return produtos.findAll(Sort.by("id")); }
    public Produto buscarProduto(Long id) {
        return produtos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Produto", id));
    }
    @Transactional
    public Produto criarProduto(Produto produto) { return produtos.save(produto); }
    @Transactional
    public void excluirProduto(Long id) {
        Produto produto = buscarProduto(id);
        if (pedidos.existsByProdutoId(id)) throw new ConflitoException("Exclua os pedidos do produto antes de excluir o cadastro.");
        produtos.delete(produto);
    }

    public List<PedidoResponse> listarPedidos() {
        return pedidos.findAll(Sort.by("id")).stream().map(PedidoResponse::from).toList();
    }
    public PedidoResponse buscarPedido(Long id) { return PedidoResponse.from(pedidoPorId(id)); }
    private Pedido pedidoPorId(Long id) {
        return pedidos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Pedido", id));
    }
    @Transactional
    public PedidoResponse criarPedido(PedidoRequest request) {
        Cliente cliente = buscarCliente(request.clienteId());
        Produto produto = buscarProduto(request.produtoId());
        if (!Boolean.TRUE.equals(produto.getEstoque())) throw new ConflitoException("O produto está indisponível em estoque.");
        return PedidoResponse.from(pedidos.save(new Pedido(cliente, produto, request.quantidade())));
    }
    @Transactional
    public void excluirPedido(Long id) { pedidos.delete(pedidoPorId(id)); }
}
