// Calificaciones de salas: el MEMBER califica una reserva suya COMPLETED (una sola vez) y cualquier
// usuario con sesión ve las calificaciones y el promedio de cada sala. Las reglas (EX-01 y EX-02)
// las aplica el backend; aquí solo se muestra el formulario cuando tiene sentido.

import { api } from "../api.js";
import { abrirModal, avisarError, esc, fecha } from "../ui.js";

/** "★★★★☆" para un puntaje de 1 a 5. */
export const estrellas = (puntaje) => {
    const n = Math.max(0, Math.min(5, Math.round(Number(puntaje) || 0)));
    return `<span class="estrellas" aria-label="${n} de 5">${"★".repeat(n)}${"☆".repeat(5 - n)}</span>`;
};

/** "★ 4.3 (3)" o "Sin calificaciones". */
export const promedioCorto = (resumen) => resumen && resumen.total > 0
    ? `<span class="estrellas">★</span> ${Number(resumen.promedio).toFixed(1)} <span class="secundario">(${resumen.total})</span>`
    : '<span class="secundario">Sin calificaciones</span>';

/** La calificación de una reserva, si ya existe (la busca en las de su sala). */
export async function calificacionDeReserva(reserva) {
    if (reserva.estado !== "COMPLETED") return null;
    const deLaSala = await api.obtener(`/api/salas/${reserva.salaId}/calificaciones`);
    return deLaSala.find((c) => c.reservaId === reserva.id) ?? null;
}

/** Bloque del detalle de la reserva: la calificación hecha, o el formulario para calificar. */
export function bloqueCalificacion(reserva, sesion, calificacion) {
    if (calificacion) {
        return `
        <div class="bloque">
            <h3>Calificación de la sala</h3>
            <div class="calificacion">
                <div>${estrellas(calificacion.puntaje)} <span class="secundario">${esc(fecha(calificacion.fecha))}</span></div>
                <p>${esc(calificacion.comentario)}</p>
            </div>
        </div>`;
    }
    if (sesion.rol !== "MEMBER" || reserva.estado !== "COMPLETED") return "";
    return `
        <div class="bloque">
            <h3>Califica la sala</h3>
            <form id="form-calificacion" class="formulario">
                <label class="campo"><span>Puntaje</span>
                    <select name="puntaje" data-tipo="numero">${[5, 4, 3, 2, 1].map((n) => `
                        <option value="${n}">${"★".repeat(n)}${"☆".repeat(5 - n)} · ${n}</option>`).join("")}
                    </select>
                </label>
                <label class="campo"><span>Comentario</span>
                    <textarea name="comentario" rows="3" maxlength="500" required
                        placeholder="Cuéntanos cómo te fue en la sala"></textarea>
                </label>
                <div class="acciones-formulario"><button class="boton boton--primario" type="submit">Enviar calificación</button></div>
            </form>
            <p class="secundario">Solo se califican reservas completadas (EX-01) y cada una una sola vez (EX-02).</p>
        </div>`;
}

/** Ventana con el resumen y la lista de calificaciones de una sala. */
export async function verCalificacionesSala(sala) {
    let resumen;
    let lista;
    try {
        [resumen, lista] = await Promise.all([
            api.obtener(`/api/salas/${sala.id}/calificaciones/resumen`),
            api.obtener(`/api/salas/${sala.id}/calificaciones`),
        ]);
    } catch (err) {
        return avisarError(err);
    }
    abrirModal(`Calificaciones · ${sala.nombre}`, `
        <div class="bloque">
            <div class="metricas">
                <div class="metrica"><div class="metrica__valor">${resumen.total > 0 ? Number(resumen.promedio).toFixed(1) : "0"}</div>
                    <div class="metrica__nombre">Promedio ${resumen.total > 0 ? estrellas(resumen.promedio) : ""}</div></div>
                <div class="metrica"><div class="metrica__valor">${resumen.total}</div>
                    <div class="metrica__nombre">Calificaciones</div></div>
            </div>
            ${lista.length === 0 ? '<p class="vacio">Esta sala todavía no tiene calificaciones.</p>' : lista.map((c) => `
                <div class="calificacion">
                    <div>${estrellas(c.puntaje)} <span class="secundario">${esc(fecha(c.fecha))} · reserva #${c.reservaId}</span></div>
                    <p>${esc(c.comentario)}</p>
                </div>`).join("")}
        </div>`);
}
