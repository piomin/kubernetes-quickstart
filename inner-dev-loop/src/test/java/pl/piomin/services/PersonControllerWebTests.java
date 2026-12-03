package pl.piomin.services;

import tools.jackson.databind.json.JsonMapper;
import org.instancio.Instancio;
import org.instancio.Select;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.piomin.services.controller.PersonController;
import pl.piomin.services.domain.Person;
import pl.piomin.services.repository.PersonRepository;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PersonController.class)
class PersonControllerWebTests {

    JsonMapper mapper = JsonMapper.builder().build();

    @Autowired
    MockMvc mvc;
    @MockitoBean
    PersonRepository repository;

    @Test
    void getByIdFound() throws Exception {
        Person person = Instancio.create(Person.class);
        when(repository.findById(person.getId())).thenReturn(Optional.of(person));
        mvc.perform(get("/persons/{id}", person.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName", is(person.getFirstName())));
    }

    @Test
    void getByIdNotFound() throws Exception {
        when(repository.findById(1)).thenReturn(Optional.empty());
        mvc.perform(get("/persons/{id}", 1))
                .andExpect(status().isNotFound());
    }

    @Test
    void getByAge() throws Exception {
        when(repository.findByAgeGreaterThan(30)).thenReturn(List.of(Instancio.create(Person.class)));
        mvc.perform(get("/persons/age/{age}", 30))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void addValid() throws Exception {
        Person person = Instancio.create(Person.class);
        when(repository.save(any(Person.class))).thenReturn(person);
        mvc.perform(post("/persons").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(person)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(person.getId())));
    }

    @ParameterizedTest
    @ValueSource(strings = {"firstName", "lastName"})
    void addBlankNameRejected(String field) throws Exception {
        Person person = Instancio.of(Person.class).set(Select.field(field), " ").create();
        mvc.perform(post("/persons").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(person)))
                .andExpect(status().isBadRequest());
        verify(repository, never()).save(any());
    }

    @Test
    void addNegativeAgeRejected() throws Exception {
        Person person = Instancio.of(Person.class).set(Select.field("age"), -1).create();
        mvc.perform(post("/persons").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(person)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateExisting() throws Exception {
        Person person = Instancio.create(Person.class);
        when(repository.existsById(person.getId())).thenReturn(true);
        mvc.perform(put("/persons").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(person)))
                .andExpect(status().isOk());
        verify(repository).save(any(Person.class));
    }

    @Test
    void updateMissingReturnsNotFound() throws Exception {
        Person person = Instancio.create(Person.class);
        when(repository.existsById(person.getId())).thenReturn(false);
        mvc.perform(put("/persons").contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(person)))
                .andExpect(status().isNotFound());
        verify(repository, never()).save(any());
    }

    @Test
    void delete() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/persons/{id}", 1)).andExpect(status().isOk());
        verify(repository).deleteById(1);
    }
}
