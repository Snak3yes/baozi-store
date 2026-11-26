"""Coleção de testes da Baozi Store."""
import json
from pathlib import Path

BASE = Path(__file__).resolve().parents[1]
OUT = BASE / 'postman'
OUT.mkdir(exist_ok=True)

def testes(linhas):
    return [{'listen': 'test', 'script': {'type': 'text/javascript', 'exec': linhas}}]

itens = []
def adicionar(numero, titulo, metodo, rota, status, corpo=None, extras=None):
    request = {'method': metodo, 'header': [], 'url': '{{baseUrl}}' + rota,
               'description': titulo + '.'}
    if corpo is not None:
        request['header'] = [{'key': 'Content-Type', 'value': 'application/json'}]
        request['body'] = {'mode': 'raw', 'raw': json.dumps(corpo, ensure_ascii=False, indent=2),
                           'options': {'raw': {'language': 'json'}}}
    linhas = [f'pm.test("HTTP {status}", () => pm.response.to.have.status({status}));']
    linhas.extend(extras or [])
    itens.append({'name': f'{numero:02d} - {titulo}', 'request': request, 'event': testes(linhas)})

adicionar(1, 'Criar Cliente', 'POST', '/clientes', 201,
          {'nome': 'João', 'clienteDesde': '2026-11-26'}, [
    'const c = pm.response.json();', 'pm.collectionVariables.set("clienteId", c.id);',
    'pm.test("Nome do cliente correto", () => pm.expect(c.nome).to.eql("João"));',
    'pm.test("Data correta", () => pm.expect(c.clienteDesde).to.eql("2026-11-26"));',
    'pm.test("Location do cliente", () => pm.expect(pm.response.headers.get("Location")).to.eql("/clientes/" + c.id));'])
adicionar(2, 'Criar Produto', 'POST', '/produtos', 201,
          {'nome': 'Baozi de porco', 'preco': 8.50, 'estoque': True}, [
    'const p = pm.response.json();', 'pm.collectionVariables.set("produtoId", p.id);',
    'pm.test("Produto e preço corretos", () => { pm.expect(p.nome).to.eql("Baozi de porco"); pm.expect(p.preco).to.eql(8.5); });',
    'pm.test("Produto disponível", () => pm.expect(p.estoque).to.eql(true));'])
# Variáveis de ID devem ser números no JSON, sem aspas.
adicionar(3, 'Criar Pedido', 'POST', '/pedidos', 201,
          {'clienteId': '{{clienteId}}', 'produtoId': '{{produtoId}}', 'quantidade': 3}, [
    'const p = pm.response.json();', 'pm.collectionVariables.set("pedidoId", p.id);',
    'pm.test("Cliente e produto vinculados", () => { pm.expect(p.clienteId).to.eql(Number(pm.collectionVariables.get("clienteId"))); pm.expect(p.produtoId).to.eql(Number(pm.collectionVariables.get("produtoId"))); });',
    'pm.test("Quantidade correta", () => pm.expect(p.quantidade).to.eql(3));'])
itens[-1]['request']['body']['raw'] = itens[-1]['request']['body']['raw'].replace('"{{clienteId}}"', '{{clienteId}}').replace('"{{produtoId}}"', '{{produtoId}}')
for numero, entidade, variavel in [(4, 'clientes', 'clienteId'), (5, 'produtos', 'produtoId'), (6, 'pedidos', 'pedidoId')]:
    adicionar(numero, f'Listar {entidade.capitalize()}', 'GET', '/' + entidade, 200, extras=[
        'const lista = pm.response.json();',
        'pm.test("Resposta é uma lista", () => pm.expect(lista).to.be.an("array"));',
        f'pm.test("Cadastro presente", () => pm.expect(lista.some(x => x.id === Number(pm.collectionVariables.get("{variavel}")))).to.eql(true));'])
for numero, entidade, variavel in [(7, 'clientes', 'clienteId'), (8, 'produtos', 'produtoId'), (9, 'pedidos', 'pedidoId')]:
    adicionar(numero, f'Consultar {entidade[:-1].capitalize()} por ID', 'GET', '/' + entidade + '/{{' + variavel + '}}', 200, extras=[
        f'pm.test("ID correto", () => pm.expect(pm.response.json().id).to.eql(Number(pm.collectionVariables.get("{variavel}"))));'])
for numero, entidade, variavel in [(10, 'pedidos', 'pedidoId'), (11, 'clientes', 'clienteId'), (12, 'produtos', 'produtoId')]:
    rota = '/' + entidade + '/{{' + variavel + '}}'
    adicionar(numero, f'Excluir {entidade[:-1].capitalize()}', 'DELETE', rota, 204, extras=[
        'pm.test("Corpo vazio", () => pm.expect(pm.response.text()).to.eql(""));',
        'pm.sendRequest(pm.variables.replaceIn("{{baseUrl}}' + rota + '"), (err, res) => {',
        '  pm.test("Excluído: consulta retorna 404", () => { pm.expect(err).to.eql(null); pm.expect(res.code).to.eql(404); });',
        '});'])

colecao = {'info': {'name': 'Baozi Store - Felipe Robert - RU 5180133',
    'description': 'Cadastro, consulta e exclusão de clientes, produtos e pedidos. Caso de teste: João compra 3 unidades de Baozi de porco, a R$ 8,50 cada.',
    'schema': 'https://schema.getpostman.com/json/collection/v2.1.0/collection.json'},
    'variable': [{'key': 'baseUrl', 'value': 'http://127.0.0.1:8080'},
                 {'key': 'clienteId', 'value': ''}, {'key': 'produtoId', 'value': ''}, {'key': 'pedidoId', 'value': ''}],
    'item': itens}
ambiente = {'name': 'Baozi Local', 'values': [{'key': 'baseUrl', 'value': 'http://127.0.0.1:8080', 'enabled': True}],
            '_postman_variable_scope': 'environment'}
for nome, dados in [('Baozi-Store.postman_collection.json', colecao), ('Baozi-Local.postman_environment.json', ambiente)]:
    (OUT / nome).write_text(json.dumps(dados, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
print('Coleção com', len(itens), 'requisições gerada em', OUT)
