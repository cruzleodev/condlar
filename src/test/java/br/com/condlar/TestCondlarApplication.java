package br.com.condlar;

import org.springframework.boot.SpringApplication;

public class TestCondlarApplication {

	public static void main(String[] args) {
		SpringApplication.from(CondlarApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
