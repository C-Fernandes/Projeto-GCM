import http.client
import json
import time
import urllib.error
import urllib.request


BASE = "http://127.0.0.1:18080"


def request(method, path, payload=None):
    data = None if payload is None else json.dumps(payload).encode("utf-8")
    req = urllib.request.Request(
        BASE + path, data=data, method=method,
        headers={"Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(req, timeout=5) as response:
            return response.status, json.load(response)
    except urllib.error.HTTPError as error:
        return error.code, json.load(error)


def expect(method, path, payload, status, expected):
    actual_status, body = request(method, path, payload)
    if actual_status != status:
        raise AssertionError(f"{method} {path}: HTTP {actual_status}, esperado {status}: {body}")
    for key, value in expected.items():
        if body.get(key) != value:
            raise AssertionError(f"{method} {path}: {key}={body.get(key)!r}, esperado {value!r}")
    print(f"{method} {path}: HTTP {actual_status}", flush=True)
    return body


for attempt in range(30):
    try:
        request("GET", "/loja/produto/123/estoque")
        break
    except (OSError, http.client.HTTPException):
        if attempt == 29:
            raise RuntimeError("A API não iniciou em 60 segundos")
        time.sleep(2)

expect("POST", "/loja/produto", {"codigo": 123, "preco": 10}, 201,
       {"codigo": 123, "preco": 10, "estoque": 0})
expect("GET", "/loja/produto/123/estoque", None, 200,
       {"codigo": 123, "estoque": 0})
expect("PUT", "/loja/produto/123/entrada", {"quantidade": 10}, 200,
       {"codigo": 123, "estoque": 10})
expect("PUT", "/loja/produto/123/saida", {"quantidade": 2}, 200,
       {"codigo": 123, "estoque": 8})
venda = expect("POST", "/loja/venda", {"itens": [{"codigo": 123, "quantidade": 3}]},
               201, {"total": 30})
if venda.get("itens") != [{"codigo": 123, "quantidade": 3, "subtotal": 30, "estoque": 5}]:
    raise AssertionError(f"Itens da venda inesperados: {venda.get('itens')!r}")
expect("GET", "/loja/produto/123/estoque", None, 200,
       {"codigo": 123, "estoque": 6})
