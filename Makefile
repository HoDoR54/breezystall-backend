.PHONY: run docker-up docker-postgres-up docker-down docker-build docker-logs db-seed db-dev test clean


run:
	./mvnw spring-boot:run


docker-up:
	docker compose --env-file .env -f docker/docker-compose.yml up -d


docker-postgres-up:
	docker compose --env-file .env -f docker/docker-compose.yml up -d postgres


docker-down:
	docker compose --env-file .env -f docker/docker-compose.yml down


docker-build:
	docker compose --env-file .env -f docker/docker-compose.yml build


docker-logs:
	docker compose --env-file .env -f docker/docker-compose.yml logs -f


db-seed:
	./mvnw spring-boot:run \
		-Dspring-boot.run.arguments="--seed"


db-dev:
	./mvnw spring-boot:run \
		-Dspring-boot.run.arguments="--seed"


test:
	./mvnw test


clean:
	./mvnw clean