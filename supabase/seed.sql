-- Datos semilla de la farmacia demo (traducidos de data/source/MockDataSource.kt).
-- Ejecutar DESPUÉS de 0001_init.sql y después de crear el usuario demo en
-- Authentication → Users → Add user: demo@inventtrack.com (marcar "Auto Confirm User").

insert into public.categorias (nombre, descripcion) values
    ('Antibióticos', 'Medicamentos para infecciones bacterianas'),
    ('Insumos',      'Material y equipo de uso clínico'),
    ('Jarabes',      'Suspensiones y jarabes pediátricos'),
    ('Analgésicos',  'Alivio del dolor y la fiebre')
on conflict (nombre) do nothing;

insert into public.productos (nombre, categoria_id, descripcion, precio, stock_actual, stock_minimo)
select v.nombre, c.id, v.descripcion, v.precio, v.stock_actual, v.stock_minimo
from (values
    (1, 'Paracetamol 500mg',  'Analgésicos',  'Caja con 20 tabletas',  25.00, 60, 10),
    (2, 'Ibuprofeno 400mg',   'Analgésicos',  'Caja con 10 tabletas',  30.00, 18, 10),
    (3, 'Azitromicina 500mg', 'Antibióticos', 'Caja con 3 tabletas',  150.00,  5,  5),
    (4, 'Suero fisiológico',  'Insumos',      'Botella 500ml',         45.00, 45, 10),
    (5, 'Jarabe pediátrico',  'Jarabes',      'Frasco 120ml',          80.00,  2, 10),
    (6, 'Amoxicilina 250mg',  'Antibióticos', 'Caja con 12 cápsulas',  60.00, 30,  8)
) as v (orden, nombre, categoria, descripcion, precio, stock_actual, stock_minimo)
join public.categorias c on c.nombre = v.categoria
where not exists (select 1 from public.productos p where p.nombre = v.nombre)
order by v.orden; -- mismos ids que MockDataSource en una base nueva

-- Historial: hoy y ayer en hora de Ecuador. Se inserta como postgres (el SQL Editor omite RLS);
-- los movimientos nuevos de la app solo entran por registrar_movimiento.
with base as (select (now() at time zone 'America/Guayaquil')::date as hoy)
insert into public.movimientos (producto_id, producto_nombre, tipo, cantidad, fecha, usuario_nombre, nota)
select p.id, p.nombre, v.tipo, v.cantidad,
       ((select hoy from base) - v.dias_atras + v.hora) at time zone 'America/Guayaquil',
       v.usuario, v.nota
from (values
    ('Azitromicina 500mg', 'ENTRADA', 20, 0, time '09:32', 'Carlos M.', 'Lote nuevo de proveedor.'),
    ('Suero fisiológico',  'SALIDA',   5, 0, time '10:15', 'Ana R.',    'Despacho a sala de atención.'),
    ('Jarabe pediátrico',  'ENTRADA', 10, 0, time '11:00', 'Carlos M.', 'Reposición de stock.'),
    ('Ibuprofeno 400mg',   'SALIDA',   4, 0, time '12:30', 'Luis G.',   'Venta directa de mostrador.'),
    ('Amoxicilina 250mg',  'ENTRADA', 30, 1, time '15:20', 'Ana R.',    'Ingreso de compra mensual.'),
    ('Ibuprofeno 400mg',   'SALIDA',  12, 1, time '16:45', 'Luis G.',   'Entrega de pedido #1042.'),
    ('Paracetamol 500mg',  'SALIDA',   8, 1, time '17:30', 'Carlos M.', 'Despacho regular a farmacia.')
) as v (producto, tipo, cantidad, dias_atras, hora, usuario, nota)
join public.productos p on p.nombre = v.producto
where not exists (select 1 from public.movimientos);

-- Lotes de ejemplo para el resumen de vencimientos de InvenBot.
insert into public.lotes (producto_id, numero_lote, fecha_vencimiento, cantidad)
select p.id, v.lote, current_date + v.dias, v.cantidad
from (values
    ('Amoxicilina 250mg',  'AMX-2401', 20, 30),
    ('Jarabe pediátrico',  'JRP-1187', 45,  2),
    ('Azitromicina 500mg', 'AZT-0932', 12,  5)
) as v (producto, lote, dias, cantidad)
join public.productos p on p.nombre = v.producto
on conflict (producto_id, numero_lote) do nothing;

-- Cuenta demo como administradora.
update public.profiles
set rol = 'admin', nombre = 'Usuario Demo'
where email = 'demo@inventtrack.com';
