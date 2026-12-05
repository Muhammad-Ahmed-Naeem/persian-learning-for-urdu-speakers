package com.persianlearning.contract.mapper;

// WP-02: implement this on the server to unpack incoming client DTOs into validated inputs/commands for the BLL.
public interface CommandMapper<Dto, Command> {

    Command toCommand(Dto dto);
}
