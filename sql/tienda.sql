DROP TABLE IF EXISTS pedido;
DROP TABLE IF EXISTS producto;
DROP TABLE IF EXISTS cliente;

CREATE TABLE cliente (
    documento VARCHAR(20)  PRIMARY KEY,
    nombre    VARCHAR(80)  NOT NULL,
    email     VARCHAR(120)
);

CREATE TABLE producto (
    id     BIGINT        PRIMARY KEY,
    nombre VARCHAR(80)   NOT NULL,
    precio NUMERIC(10,2) NOT NULL CHECK (precio >= 0),
    stock  INT           NOT NULL CHECK (stock >= 0)
);

CREATE TABLE pedido (
    id                BIGSERIAL   PRIMARY KEY,
    producto_id       BIGINT      NOT NULL REFERENCES producto(id),
    cliente_documento VARCHAR(20) NOT NULL REFERENCES cliente(documento),
    cantidad          INT         NOT NULL CHECK (cantidad > 0),
    creado            TIMESTAMP   NOT NULL DEFAULT now()
);

INSERT INTO cliente (documento, nombre, email) VALUES
    ('1001', 'Ana',   'ana@correo.icesi.edu.co'),
    ('2002', 'Luis',  'luis@correo.icesi.edu.co'),
    ('3003', 'Sofía', 'sofia@correo.icesi.edu.co');

INSERT INTO producto (id, nombre, precio, stock) VALUES
    (1, 'Cuaderno argollado',           12000,  40),
    (2, 'Bolígrafo',                     2500, 100),
    (3, 'Termo de acero',               38000,  12),
    (4, 'Buso con capota',              89000,   8),
    (5, 'Gorra',                        25000,  15),
    (6, 'Libreta de dibujo',            18000,   0),
    (7, 'Camiseta edición aniversario', 45000,   5);

-- Luis ya compró 2 camisetas de la edición aniversario
INSERT INTO pedido (producto_id, cliente_documento, cantidad) VALUES
    (7, '2002', 2);
