package pl.piomin.services.repository;

import org.springframework.data.repository.CrudRepository;
import pl.piomin.services.domain.Person;

import java.util.List;

public interface PersonRepository extends CrudRepository<Person, Integer> {
    List<Person> findByAgeGreaterThan(int age);
}
