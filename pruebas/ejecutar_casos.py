"""Ejecuta los casos de prueba funcionales de docs/casos-de-prueba.md contra una instancia de OmniMelody.
Uso: python -X utf8 pruebas/ejecutar_casos.py http://localhost:8080 resultados.json
Crea cuentas, pedidos y una reseña de prueba: usarlo solo contra una instancia local, nunca contra producción."""
import json
import re
import sys
import time
import urllib.error
import urllib.request

BASE, OUT = sys.argv[1].rstrip('/'), sys.argv[2]
FLAUTA, GUIA, GUITARRA, PARTITURA_PERUANA = 8, 6, 1, 12
APPROVED = {"metodoPago": "TARJETA", "detallesPago": {"numero": "4111 1111 1111 1111", "titular": "Caso Prueba", "vencimiento": "12/30", "cvv": "123"}}
DECLINED = {"metodoPago": "TARJETA", "detallesPago": {"numero": "4000 0000 0000 0002", "titular": "Caso Prueba", "vencimiento": "12/30", "cvv": "123"}}
SUFFIX = str(int(time.time()))[-6:]


def call(method, path, body=None, token=None):
    data = None if body is None else json.dumps(body).encode()
    req = urllib.request.Request(BASE + path, data=data, method=method)
    req.add_header('Content-Type', 'application/json')
    if token:
        req.add_header('Authorization', 'Bearer ' + token)
    try:
        with urllib.request.urlopen(req, timeout=30) as r:
            raw = r.read()
            return r.status, dict(r.headers), raw
    except urllib.error.HTTPError as e:
        return e.code, dict(e.headers), e.read()


def js(raw):
    try:
        return json.loads(raw or b'null')
    except ValueError:
        return None


def register(tag):
    n = SUFFIX + tag
    body = {"nombres": "Caso", "apellidos": "Prueba", "dni": ("7" + n)[-8:].rjust(8, '1'), "email": f"caso{n}@prueba.pe",
            "usuario": f"caso{n}", "telefono": "", "contrasena": "Clave2026", "confirmacion": "Clave2026"}
    status, _, raw = call('POST', '/api/auth/registro', body)
    return status, js(raw), body


def new_customer(tag):
    status, data, body = register(tag)
    assert status == 201, (status, data)
    return data['token'], body


def address(token, departamento='Lima'):
    body = {"alias": "Casa", "direccion": "Av. Arequipa 1234", "distrito": "Lince", "provincia": departamento,
            "departamento": departamento, "referencia": "", "telefono": "987654321"}
    status, _, raw = call('POST', '/api/direcciones', body, token)
    assert status == 201, (status, raw)
    return js(raw)['id']


def stock(pid):
    return js(call('GET', f'/api/productos/{pid}')[2])['stock']


def checkout(token, addr, payment, tipo='BOLETA'):
    body = {"idDireccion": addr, **payment, "comprobante": {"tipo": tipo}}
    status, _, raw = call('POST', '/api/pedidos', body, token)
    return status, js(raw)


def admin_token():
    return js(call('POST', '/api/auth/login', {"identificador": "admin", "contrasena": "Admin2026!"})[2])['token']


results = []


def case(cid):
    def wrap(fn):
        try:
            ok, obtained = fn()
        except Exception as e:  # el caso falla, pero la ejecución sigue con los demás
            ok, obtained = False, f'Error al ejecutar: {e!r}'
        results.append({'id': cid, 'ok': bool(ok), 'obtenido': obtained})
        ok = bool(ok)
        print(cid, 'APROBADO' if ok else 'FALLIDO', '|', obtained)
        return fn
    return wrap


@case('CP-01')
def _():
    status, data, body = register('01')
    return status == 201 and bool(data.get('token')), f"HTTP {status}; cuenta {body['usuario']} creada y sesión iniciada (token emitido)"


@case('CP-02')
def _():
    body = {"nombres": "Caso", "apellidos": "Prueba", "dni": "4567891", "email": f"dni{SUFFIX}@prueba.pe", "usuario": f"dni{SUFFIX}",
            "telefono": "", "contrasena": "Clave2026", "confirmacion": "Clave2026"}
    status, _, raw = call('POST', '/api/auth/registro', body)
    msg = json.dumps(js(raw), ensure_ascii=False)
    return status in (400, 422) and '8 d' in msg, f"HTTP {status}; mensaje en el campo dni: «{js(raw).get('campos', {}).get('dni')}»"


@case('CP-03')
def _():
    _, _, body = register('03')
    dup = dict(body, dni=("6" + SUFFIX + "3")[-8:], usuario=body['usuario'] + 'x')
    status, _, raw = call('POST', '/api/auth/registro', dup)
    return status == 409, f"HTTP {status}; {js(raw).get('mensaje') or js(raw).get('campos')}"


@case('CP-04')
def _():
    _, body = new_customer('04')
    s1, _, r1 = call('POST', '/api/auth/login', {"identificador": body['usuario'], "contrasena": "Clave2026"})
    s2, _, r2 = call('POST', '/api/auth/login', {"identificador": body['email'], "contrasena": "Clave2026"})
    return s1 == 200 and s2 == 200, f"Con usuario: HTTP {s1}; con correo: HTTP {s2}; ambos devuelven token de sesión"


@case('CP-05')
def _():
    _, body = new_customer('05')
    s1, _, r1 = call('POST', '/api/auth/login', {"identificador": body['usuario'], "contrasena": "Incorrecta1"})
    s2, _, r2 = call('POST', '/api/auth/login', {"identificador": "no.existe." + SUFFIX, "contrasena": "Incorrecta1"})
    m1, m2 = js(r1).get('mensaje'), js(r2).get('mensaje')
    return s1 == 401 and s2 == 401 and m1 == m2, f"HTTP {s1} y {s2}; mismo mensaje en ambos casos: «{m1}»"


@case('CP-06')
def _():
    _, body = new_customer('06')
    codes = [call('POST', '/api/auth/login', {"identificador": body['usuario'], "contrasena": "Incorrecta1"})[0] for _ in range(5)]
    status, headers, raw = call('POST', '/api/auth/login', {"identificador": body['usuario'], "contrasena": "Clave2026"})
    retry = {k.lower(): v for k, v in headers.items()}.get('retry-after')
    return codes == [401] * 5 and status == 429 and retry, f"5 intentos fallidos: {codes}; 6.º intento con la clave correcta: HTTP {status}, Retry-After {retry} s, «{js(raw).get('mensaje')}»"


@case('CP-07')
def _():
    status, _, raw = call('GET', '/api/productos?texto=yamaha')
    names = [p['nombre'] for p in js(raw)]
    s2, _, r2 = call('GET', '/api/productos?idCategoria=1&precioMax=500')
    prices = [p['precio'] for p in js(r2)]
    return status == 200 and names and all(p <= 500 for p in prices), f"«yamaha»: {len(names)} resultados ({', '.join(names)}); Cuerdas con precio ≤ S/ 500: {len(prices)} productos, todos dentro del límite"


@case('CP-08')
def _():
    token, _ = new_customer('08')
    disponible = stock(GUITARRA)
    status, _, raw = call('POST', '/api/carrito/items', {"idProducto": GUITARRA, "cantidad": disponible + 1}, token)
    return status == 409, f"Stock disponible {disponible}; pedir {disponible + 1}: HTTP {status}, «{js(raw).get('mensaje')}»"


@case('CP-09')
def _():
    token, _ = new_customer('09')
    call('POST', '/api/carrito/items', {"idProducto": FLAUTA, "cantidad": 1}, token)
    lima = js(call('GET', '/api/carrito/totales?departamento=Lima', token=token)[2])
    cusco = js(call('GET', '/api/carrito/totales?departamento=Cusco', token=token)[2])
    token2, _ = new_customer('19')
    call('POST', '/api/carrito/items', {"idProducto": GUIA}, token2)
    digital = js(call('GET', '/api/carrito/totales?departamento=Cusco', token=token2)[2])
    ok = lima['costoEnvio'] == 15 and cusco['costoEnvio'] == 25 and digital['costoEnvio'] == 0 and abs(lima['subtotal'] + lima['igv'] - 79) < 0.02
    return ok, f"Flauta S/ 79 (IGV incluido): base {lima['subtotal']} + IGV {lima['igv']}; envío Lima {lima['costoEnvio']}, Cusco {cusco['costoEnvio']}; pedido solo digital: envío {digital['costoEnvio']}"


@case('CP-10')
def _():
    token, _ = new_customer('10')
    addr = address(token)
    call('POST', '/api/carrito/items', {"idProducto": FLAUTA, "cantidad": 1}, token)
    before = stock(FLAUTA)
    status, data = checkout(token, addr, DECLINED)
    orders = js(call('GET', '/api/pedidos', token=token)[2])
    return status == 402 and not orders and stock(FLAUTA) == before, f"HTTP {status}, motivo «{data.get('campos', {}).get('motivo')}»; pedidos del cliente: {len(orders)}; stock de la flauta sin cambios ({before})"


state = {}


@case('CP-11')
def _():
    token, _ = new_customer('11')
    addr = address(token)
    call('POST', '/api/carrito/items', {"idProducto": FLAUTA, "cantidad": 1}, token)
    call('POST', '/api/carrito/items', {"idProducto": GUIA}, token)
    before = stock(FLAUTA)
    status, data = checkout(token, addr, APPROVED)
    after = stock(FLAUTA)
    cart = js(call('GET', '/api/carrito', token=token)[2])
    comp = data.get('comprobante', {})
    state.update(token=token, order=data['pedido']['id'])
    ok = status == 201 and data['pedido']['estado'] == 'PAGADO' and comp.get('serie') == 'B001' and after == before - 1 and not cart['lines']
    return ok, f"HTTP {status}; pedido N.º {data['pedido']['id']} {data['pedido']['estado']}; comprobante {comp.get('serie')}-{comp.get('numero')}; stock flauta {before} → {after}; carrito vacío"


@case('CP-12')
def _():
    token = state['token']
    downloads = js(call('GET', '/api/descargas', token=token)[2])
    line = downloads[0]['detalle']['id']
    status, headers, raw = call('GET', f'/api/descargas/{line}/archivo', token=token)
    ctype = {k.lower(): v for k, v in headers.items()}.get('content-type')
    state['line'] = line
    return status == 200 and ctype == 'application/pdf' and raw[:4] == b'%PDF', f"HTTP {status}; Content-Type {ctype}; el archivo empieza con %PDF ({len(raw)} bytes)"


@case('CP-13')
def _():
    other, _ = new_customer('13')
    status, _, raw = call('GET', f"/api/descargas/{state['line']}/archivo", token=other)
    s2, _, _ = call('GET', '/assets/files/guia-practica-guitarra.pdf')
    return status == 403 and s2 == 404, f"Otro cliente pide la descarga ajena: HTTP {status} ({js(raw).get('error')}); acceso directo al PDF por URL pública: HTTP {s2}"


@case('CP-14')
def _():
    token, _ = new_customer('14')
    addr = address(token)
    call('POST', '/api/carrito/items', {"idProducto": PARTITURA_PERUANA}, token)
    status, data = checkout(token, addr, {"metodoPago": "TRANSFERENCIA"})
    acceso = js(call('GET', f'/api/productos/{PARTITURA_PERUANA}/acceso', token=token)[2])
    descargas = js(call('GET', '/api/descargas', token=token)[2])
    state.update(transfer_token=token, transfer_order=data['pedido']['id'])
    ok = status == 201 and data['pedido']['estado'] == 'PENDIENTE_PAGO' and not data.get('comprobante') and not descargas
    return ok, f"HTTP {status}; pedido N.º {data['pedido']['id']} {data['pedido']['estado']}, sin comprobante; acceso al producto: {acceso.get('estado')}; descargas disponibles: {len(descargas)}"


@case('CP-15')
def _():
    status, _, raw = call('GET', '/api/admin/dashboard', token=state['transfer_token'])
    s2, _, _ = call('GET', '/api/admin/dashboard')
    return status == 403 and s2 == 401, f"Cliente autenticado: HTTP {status} ({js(raw).get('error')}); sin sesión: HTTP {s2}"


@case('CP-16')
def _():
    admin = admin_token()
    order = state['transfer_order']
    status, _, raw = call('POST', f'/api/admin/pedidos/{order}/confirmar-transferencia', {}, admin)
    detail = js(call('GET', f'/api/pedidos/{order}', token=state['transfer_token'])[2])
    descargas = js(call('GET', '/api/descargas', token=state['transfer_token'])[2])
    ok = status == 200 and detail['pedido']['estado'] == 'PAGADO' and len(descargas) == 1
    return ok, f"HTTP {status}; pedido N.º {order} pasa a {detail['pedido']['estado']}; descargas disponibles: {len(descargas)}"


@case('CP-17')
def _():
    admin = admin_token()
    order = state['order']
    s1, _, r1 = call('POST', f'/api/admin/pedidos/{order}/avanzar-envio', {}, admin)
    code = js(r1).get('codigoSeguimiento')
    s2, _, r2 = call('POST', f'/api/admin/pedidos/{order}/avanzar-envio', {}, admin)
    s3, _, _ = call('POST', f'/api/admin/pedidos/{order}/avanzar-envio', {}, admin)
    ok = js(r1).get('estado') == 'ENVIADO' and re.fullmatch(r'OM\d{10}', code or '') and js(r2).get('estado') == 'ENTREGADO' and s3 == 409
    return ok, f"1.º: {js(r1).get('estado')} con código {code}; 2.º: {js(r2).get('estado')}; 3.º: HTTP {s3} (ya no hay siguiente estado)"


@case('CP-18')
def _():
    token = state['token']
    status, _, raw = call('POST', f'/api/productos/{FLAUTA}/resenas', {"calificacion": 5, "comentario": "Muy buena flauta para empezar."}, token)
    s2, _, _ = call('POST', f'/api/productos/{FLAUTA}/resenas', {"calificacion": 4, "comentario": "Segunda reseña."}, token)
    other, _ = new_customer('18')
    s3, _, r3 = call('POST', f'/api/productos/{FLAUTA}/resenas', {"calificacion": 5, "comentario": "Sin haberla comprado."}, other)
    return status == 201 and s2 == 409 and s3 == 403, f"Comprador: HTTP {status}; segunda reseña del mismo cliente: HTTP {s2}; cliente sin compra: HTTP {s3} («{js(r3).get('mensaje')}»)"


@case('CP-19')
def _():
    status, _, raw = call('DELETE', f'/api/admin/productos/{FLAUTA}', token=admin_token())
    return status == 409, f"HTTP {status}; «{js(raw).get('mensaje')}»"


@case('CP-20')
def _():
    _, headers, _ = call('GET', '/')
    h = {k.lower(): v for k, v in headers.items()}
    s2, h2, _ = call('GET', '/api/auth/login')
    allow = {k.lower(): v for k, v in h2.items()}.get('allow')
    ok = "default-src 'self'" in h.get('content-security-policy', '') and h.get('x-frame-options') == 'DENY' and h.get('x-content-type-options') == 'nosniff' and s2 == 405
    return ok, f"CSP, X-Frame-Options {h.get('x-frame-options')}, X-Content-Type-Options {h.get('x-content-type-options')}, Strict-Transport-Security «{h.get('strict-transport-security', 'no enviada')}»; GET a un endpoint POST: HTTP {s2}, Allow: {allow}"


json.dump({'base': BASE, 'fecha': time.strftime('%d/%m/%Y %H:%M'), 'casos': results}, open(OUT, 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('Aprobados:', sum(r['ok'] for r in results), 'de', len(results))
