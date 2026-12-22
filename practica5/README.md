# Práctica 5: Monitores: Candados y Condiciones

Implementación de los ejercicios correspondientes a la **Práctica 05** de la materia de **Cómputación Concurrente**.

## Contenido

### `src/`

Contiene las implementaciones en **Java** de los ejercicios solicitados en la práctica.

### `docs/`

Contiene el documento **`Practica05.pdf`**, donde se presentan las respuestas a los ejercicios de la práctica.

## Ejecución
Para la ejecución de los programas, se debe contar con Java 21 LTS.

## Comandos 
Para compilar las clases del ejercicio 2 usamos 
```bash
javac -d . MultiWriterFifoReadWriteLock.java
javac -d . TestMultiWriterFifo.java
```

Y para ejecutar el test 
```bash
java unam.fc.concurrent.p5monitores.TestMultiWriterFifo
```
