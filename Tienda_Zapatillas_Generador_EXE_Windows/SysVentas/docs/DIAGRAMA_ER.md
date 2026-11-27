# Diagrama entidad-relación (referencia para SQL Power Architect)

```mermaid
erDiagram
  PERFIL ||--o{ USUARIO : asigna
  USUARIO ||--o{ VENTA : registra
  CLIENTE ||--o{ VENTA : realiza
  VENTA ||--|{ VENTA_DETALLE : contiene
  PRODUCTO ||--o{ VENTA_DETALLE : aparece
  CATEGORIA ||--o{ PRODUCTO : clasifica
  MARCA ||--o{ PRODUCTO : identifica
  UNID_MEDIDA ||--o{ PRODUCTO : mide
  PROVEEDOR ||--o{ COMPRA : abastece
  USUARIO ||--o{ COMPRA : registra
  COMPRA ||--|{ COMPRA_DETALLE : contiene
  PRODUCTO ||--o{ COMPRA_DETALLE : adquirido
```

Para el modelo físico exacto, importar `../src/main/resources/schema_sv.sql` en SQL Power Architect. Las claves foráneas y tipos definitivos están declarados en ese DDL.
