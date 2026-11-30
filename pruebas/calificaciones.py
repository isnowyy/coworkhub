#!/usr/bin/env python3
"""Escenarios de aceptación de la calificación de salas.

Uso (con la API recién arrancada, cualquier hora):
    python3 pruebas/calificaciones.py                                   ejecuta los escenarios
    python3 pruebas/calificaciones.py --exportar docs/calificaciones.postman_collection.json
                                                                escribe la colección de Postman

Solo usa la biblioteca estándar de Python 3. Los datos salen de import.sql:
  ana (MEMBER, miembro 1): reserva 1 COMPLETED en la sala 1 y reserva 8 CONFIRMED.
  luis (MEMBER, miembro 2): reserva 2 COMPLETED.
"""
import argparse
import json
import sys
import urllib.error
import urllib.request

BASE = "http://localhost:8080"
NOMBRE = "CoWorkHub · Calificación de salas"

LOGIN_ADMIN = {"usuario": "admin", "contrasena": "admin123"}
LOGIN_ANA = {"usuario": "ana", "contrasena": "ana123"}


def paso(nombre, metodo, ruta, token=None, cuerpo=None, estado=200, codigo=None, comprobar=None, guardar=None,
         largo=None):
    return dict(nombre=nombre, metodo=metodo, ruta=ruta, token=token, cuerpo=cuerpo, estado=estado, codigo=codigo,
                comprobar=comprobar or {}, guardar=guardar or {}, largo=largo)


PASOS = [
    paso("0 · Login admin", "POST", "/auth/login", cuerpo=LOGIN_ADMIN, guardar={"tokenAdmin": "token"}),
    paso("0 · Login ana (MEMBER)", "POST", "/auth/login", cuerpo=LOGIN_ANA, guardar={"tokenAna": "token"}),
    paso("1 · Ana califica su reserva 1 (COMPLETED) → 201", "POST", "/api/reservas/1/calificacion", "tokenAna",
         {"puntaje": 4, "comentario": "Buena sala, el proyector tarda en encender"}, estado=201,
         comprobar={"reservaId": 1, "puntaje": 4, "comentario": "Buena sala, el proyector tarda en encender"}),
    paso("2 · Califica otra vez la misma reserva → 409 EX-02", "POST", "/api/reservas/1/calificacion", "tokenAna",
         {"puntaje": 5, "comentario": "Otra vez"}, estado=409, codigo="EX-02"),
    paso("3 · Califica su reserva 8 (CONFIRMED) → 409 EX-01", "POST", "/api/reservas/8/calificacion", "tokenAna",
         {"puntaje": 5, "comentario": "Todavía no la uso"}, estado=409, codigo="EX-01"),
    paso("4a · Puntaje 6 → 400", "POST", "/api/reservas/1/calificacion", "tokenAna",
         {"puntaje": 6, "comentario": "Excelente"}, estado=400, codigo="VALIDACION"),
    paso("4b · Comentario en blanco → 400", "POST", "/api/reservas/1/calificacion", "tokenAna",
         {"puntaje": 3, "comentario": "   "}, estado=400, codigo="VALIDACION"),
    paso("5 · Ana califica la reserva 2 (de luis) → 403", "POST", "/api/reservas/2/calificacion", "tokenAna",
         {"puntaje": 1, "comentario": "No es mía"}, estado=403, codigo="ACCESO_DENEGADO"),
    paso("6 · POST sin token → 401", "POST", "/api/reservas/1/calificacion", None,
         {"puntaje": 4, "comentario": "Sin sesión"}, estado=401),
    paso("7 · Resumen de la sala 1 → total 1, promedio 4.0", "GET", "/api/salas/1/calificaciones/resumen", "tokenAna",
         comprobar={"salaId": 1, "total": 1, "promedio": 4.0}),
    paso("7b · Calificaciones de la sala 1 (sin datos del miembro)", "GET", "/api/salas/1/calificaciones", "tokenAdmin",
         largo=1, comprobar={"0.reservaId": 1, "0.puntaje": 4}),
    paso("7c · Resumen de la sala 2 (dato de import.sql) → total 1, promedio 5.0", "GET",
         "/api/salas/2/calificaciones/resumen", "tokenAdmin", comprobar={"total": 1, "promedio": 5.0}),
    paso("7d · Resumen de una sala sin calificaciones → 0 y 0", "GET", "/api/salas/6/calificaciones/resumen",
         "tokenAdmin", comprobar={"total": 0, "promedio": 0}),
    paso("8 · Calificaciones de una sala que no existe → 404", "GET", "/api/salas/999/calificaciones", "tokenAdmin",
         estado=404, codigo="NO_ENCONTRADO"),
]



def llamar(metodo, ruta, token=None, cuerpo=None):
    datos = None if cuerpo is None else json.dumps(cuerpo).encode()
    encabezados = {"Accept": "application/json"}
    if cuerpo is not None:
        encabezados["Content-Type"] = "application/json"
    if token:
        encabezados["Authorization"] = "Bearer " + token
    solicitud = urllib.request.Request(BASE + ruta, data=datos, method=metodo, headers=encabezados)
    try:
        with urllib.request.urlopen(solicitud) as r:
            texto = r.read().decode()
            return r.status, json.loads(texto) if texto else None
    except urllib.error.HTTPError as e:
        texto = e.read().decode()
        try:
            return e.code, json.loads(texto) if texto else None
        except ValueError:
            return e.code, texto


def leer(objeto, camino):
    for parte in camino.split("."):
        objeto = objeto[int(parte)] if parte.isdigit() else objeto[parte]
    return objeto


def ejecutar():
    variables, filas, fallidos = {}, [], 0
    for p in PASOS:
        estado, respuesta = llamar(p["metodo"], p["ruta"], variables.get(p["token"]) if p["token"] else None,
                                   p["cuerpo"])
        fallas = []
        if estado != p["estado"]:
            fallas.append("HTTP %s (se esperaba %s)" % (estado, p["estado"]))
        if p["codigo"] and not (isinstance(respuesta, dict) and respuesta.get("codigo") == p["codigo"]):
            fallas.append("codigo %s (se esperaba %s)" % (
                respuesta.get("codigo") if isinstance(respuesta, dict) else "-", p["codigo"]))
        if not fallas:
            for campo, esperado in p["comprobar"].items():
                try:
                    obtenido = leer(respuesta, campo)
                except (KeyError, IndexError, TypeError):
                    obtenido = "<no está>"
                if obtenido != esperado:
                    fallas.append("%s = %s (se esperaba %s)" % (campo, obtenido, esperado))
            if p["largo"] is not None and (not isinstance(respuesta, list) or len(respuesta) != p["largo"]):
                fallas.append("largo %s (se esperaba %s)" % (
                    len(respuesta) if isinstance(respuesta, list) else "-", p["largo"]))
            for variable, campo in p["guardar"].items():
                variables[variable] = leer(respuesta, campo)
        detalle = respuesta.get("codigo", "") if isinstance(respuesta, dict) else ""
        print("  %s %-72s %s %s" % ("❌" if fallas else "✅", p["nombre"], estado, detalle))
        for f in fallas:
            print("       → " + f)
        fallidos += bool(fallas)
    print("\n%d de %d pasos correctos" % (len(PASOS) - fallidos, len(PASOS)))
    return fallidos


def js_acceso(camino):
    return "json" + "".join("[%s]" % (p if p.isdigit() else json.dumps(p)) for p in camino.split("."))


def exportar(archivo):
    items = []
    for p in PASOS:
        pruebas = ["pm.test('HTTP %d', () => pm.response.to.have.status(%d));" % (p["estado"], p["estado"])]
        if p["codigo"] or p["comprobar"] or p["guardar"] or p["largo"] is not None:
            pruebas.append("const json = pm.response.json();")
        if p["codigo"]:
            pruebas.append("pm.test('codigo %s', () => pm.expect(json.codigo).to.eql(%s));"
                           % (p["codigo"], json.dumps(p["codigo"])))
        for campo, esperado in p["comprobar"].items():
            pruebas.append("pm.test('%s = %s', () => pm.expect(%s).to.eql(%s));"
                           % (campo, json.dumps(esperado, ensure_ascii=False), js_acceso(campo),
                              json.dumps(esperado, ensure_ascii=False)))
        if p["largo"] is not None:
            pruebas.append("pm.test('%d elementos', () => pm.expect(json).to.have.lengthOf(%d));"
                           % (p["largo"], p["largo"]))
        for variable, campo in p["guardar"].items():
            pruebas.append("pm.collectionVariables.set(%s, %s);" % (json.dumps(variable), js_acceso(campo)))
        encabezados = []
        if p["cuerpo"] is not None:
            encabezados.append({"key": "Content-Type", "value": "application/json"})
        if p["token"]:
            encabezados.append({"key": "Authorization", "value": "Bearer {{%s}}" % p["token"]})
        solicitud = {"method": p["metodo"], "header": encabezados,
                     "url": {"raw": "{{baseUrl}}" + p["ruta"], "host": ["{{baseUrl}}"],
                             "path": [x for x in p["ruta"].split("/") if x]}}
        if p["cuerpo"] is not None:
            solicitud["body"] = {"mode": "raw", "raw": json.dumps(p["cuerpo"], ensure_ascii=False, indent=2),
                                 "options": {"raw": {"language": "json"}}}
        items.append({"name": p["nombre"], "request": solicitud,
                      "event": [{"listen": "test", "script": {"type": "text/javascript", "exec": pruebas}}]})
    coleccion = {
        "info": {"name": NOMBRE,
                 "description": "Los 8 escenarios de la calificación de salas (más algunas comprobaciones extra). Arranca la API "
                                "recién iniciada y ejecuta la colección completa, en orden (Run collection).",
                 "schema": "https://schema.getpostman.com/json/collection/v2.1.0/collection.json"},
        "variable": [{"key": "baseUrl", "value": BASE}],
        "item": items,
    }
    with open(archivo, "w", encoding="utf-8") as f:
        json.dump(coleccion, f, ensure_ascii=False, indent=2)
        f.write("\n")
    print("Colección escrita en %s (%d solicitudes)" % (archivo, len(items)))


if __name__ == "__main__":
    analizador = argparse.ArgumentParser(description=NOMBRE)
    analizador.add_argument("--exportar", metavar="ARCHIVO", help="solo escribe la colección de Postman")
    analizador.add_argument("--base", default=BASE, help="URL de la API (por defecto %s)" % BASE)
    argumentos = analizador.parse_args()
    BASE = argumentos.base
    if argumentos.exportar:
        exportar(argumentos.exportar)
        sys.exit(0)
    try:
        sys.exit(1 if ejecutar() else 0)
    except urllib.error.URLError as e:
        print("No se pudo conectar con la API en %s (%s). ¿Está arrancada?" % (BASE, e.reason))
        sys.exit(2)
