package com.tomato.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class CreateActorsResponse {

    private List<ActorCredentials> riders;
    private List<ActorCredentials> restaurants;
    private List<ActorCredentials> customers;

    private Integer riderCapacity;
}