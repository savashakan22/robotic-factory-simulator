package fr.tp.slr201.projects.robotsim.service.simulation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
class HelloController {

	@GetMapping("/hello")
	Greeting hello(@RequestParam(defaultValue = "World") String name) {
		return new Greeting("Hello, " + name + "!");
	}

	record Greeting(String message) {
	}
}
