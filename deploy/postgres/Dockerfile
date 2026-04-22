FROM postgres:16-alpine

COPY init/01-create-photogram-databases.sh /docker-entrypoint-initdb.d/01-create-photogram-databases.sh

RUN sed -i 's/\r$//' /docker-entrypoint-initdb.d/01-create-photogram-databases.sh \
    && chmod 644 /docker-entrypoint-initdb.d/01-create-photogram-databases.sh
