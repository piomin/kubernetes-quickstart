package pl.piomin.ch9;

import tools.jackson.databind.json.JsonMapper;
import org.instancio.Instancio;
import org.instancio.Select;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.piomin.ch9.controller.PersonController;
import pl.piomin.ch9.domain.Person;
import pl.piomin.ch9.repository.PersonRepository;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PersonController.class)
public class PersonControllerUnitTests {

    JsonMapper mapper = JsonMapper.builder().build();

    @Autowired
    MockMvc mvc;
    @MockitoBean
    PersonRepository repository;

    @Test
    public void testAdd() throws Exception {
        Person person = Instancio.of(Person.class).create();
        when(repository.save(Mockito.any(Person.class)))
                .thenReturn(person);
        mvc.perform(post("/persons").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(person)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(person.getId())));
    }

    @Test
    public void testFind() throws Exception {
        Person person = Instancio.of(Person.class).create();
        when(repository.findById(person.getId())).thenReturn(Optional.of(person));
        mvc.perform(get("/persons/{id}", person.getId()).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.firstName", is(person.getFirstName())));
    }

    @Test
    public void testFindNotFound() throws Exception {
        when(repository.findById(1)).thenReturn(Optional.empty());
        mvc.perform(get("/persons/{id}", 1))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testAddInvalid() throws Exception {
        Person person = Instancio.of(Person.class)
                .set(Select.field("firstName"), "")
                .create();
        mvc.perform(post("/persons").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(person)))
                .andExpect(status().isBadRequest());
    }

    @Test
    public void testUpdateNotFound() throws Exception {
        Person person = Instancio.of(Person.class).create();
        when(repository.existsById(person.getId())).thenReturn(false);
        mvc.perform(put("/persons").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(person)))
                .andExpect(status().isNotFound());
    }

    @Test
    public void testAddNegativeAge() throws Exception {
        Person person = Instancio.of(Person.class)
                .set(Select.field("age"), -1)
                .create();
        mvc.perform(post("/persons").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(person)))
                .andExpect(status().isBadRequest());
        verify(repository, never()).save(any());
    }

    @Test
    public void testUpdateExisting() throws Exception {
        Person person = Instancio.of(Person.class).create();
        when(repository.existsById(person.getId())).thenReturn(true);
        mvc.perform(put("/persons").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(person)))
                .andExpect(status().isOk());
        verify(repository).save(any(Person.class));
    }

    @Test
    public void testFindByAge() throws Exception {
        when(repository.findByAgeGreaterThan(30)).thenReturn(List.of(Instancio.of(Person.class).create()));
        mvc.perform(get("/persons/age/{age}", 30))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    public void testDelete() throws Exception {
        mvc.perform(delete("/persons/{id}", 1))
                .andExpect(status().isOk());
        verify(repository).deleteById(1);
    }

}
