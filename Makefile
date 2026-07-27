.PHONY: run db-seed db-dev test clean


run:
	./mvnw spring-boot:run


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