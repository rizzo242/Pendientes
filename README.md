# Pendientes

Aplicación Android personal para mantener dos listas ordenadas por prioridad:
películas y series que quieres ver próximamente.

## Funciones de la versión 1.0

- Pantalla inicial con `PELÍCULAS` y `SERIES`.
- Buscador automático de títulos mediante TMDB, configurado para España y español.
- Selección preferente de carteles en español y posibilidad de cambiar entre los disponibles.
- Ficha con prioridad, cartel, título, año, género y dirección o creación.
- Plataforma disponible en España para las series, cuando TMDB dispone del dato.
- Botones de tráiler, sinopsis y FilmAffinity.
- Todos los datos y enlaces se pueden corregir manualmente.
- Flechas para navegar por las fichas.
- Modo `ORDENAR`: las mismas flechas cambian la prioridad del título.
- Eliminación con confirmación.
- Datos guardados localmente en el teléfono.
- Exportación e importación de una copia de seguridad JSON.

## Configurar el buscador

TMDB exige un token gratuito para consultar su catálogo:

1. Crea una cuenta en [TMDB](https://www.themoviedb.org/signup).
2. Entra en `Ajustes > API` y solicita acceso para uso personal.
3. Copia el valor `API Read Access Token`.
4. En Pendientes, abre `Configuración`, pega el token y pulsa `Guardar`.

El token se guarda solo en el teléfono y no se incluye en las copias de seguridad.

## FilmAffinity

FilmAffinity no ofrece una API pública para enlazar automáticamente cada ficha.
Pendientes crea inicialmente una búsqueda por el título español. El enlace se
puede sustituir desde `Editar ficha` por la dirección exacta de la película o serie.

## Compilar

El proyecto usa Java 17, Android Gradle Plugin 9.2.1, `minSdk 26` y no necesita
dependencias externas. Se puede abrir directamente con Android Studio 2026.1.2
o posterior.

También incluye `.github/workflows/build-apk.yml`. Al subir el proyecto a un
repositorio de GitHub, la acción genera automáticamente el artefacto
`Pendientes-Android`, que contiene `Pendientes-v1.0.apk`.

## Privacidad y atribución

La aplicación no incluye publicidad, analítica, cuentas ni sincronización. Los
datos e imágenes del catálogo proceden de TMDB. La disponibilidad en plataformas
procede de JustWatch a través de TMDB.

This product uses the TMDB API but is not endorsed or certified by TMDB.
