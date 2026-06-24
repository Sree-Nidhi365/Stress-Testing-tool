package com.stresstester.model;

/**
 * Represents a single test case result after running both solutions.
 */
public class TestCase {

    public enum Status { PASS, FAIL, ERROR }
    public enum InputType { ARRAY, STRING, MATRIX }

    private final int id;
    private final String input;
    private String bruteOutput;
    private String optimizedOutput;
    private Status status;
    private String errorMessage;

    public TestCase(int id, String input) {
        this.id = id;
        this.input = input;
        this.status = Status.ERROR;
    }

    public int getId()                        { return id; }
    public String getInput()                  { return input; }
    public String getBruteOutput()            { return bruteOutput; }
    public String getOptimizedOutput()        { return optimizedOutput; }
    public Status getStatus()                 { return status; }
    public String getErrorMessage()           { return errorMessage; }

    public void setBruteOutput(String o)      { this.bruteOutput = o; }
    public void setOptimizedOutput(String o)  { this.optimizedOutput = o; }
    public void setStatus(Status s)           { this.status = s; }
    public void setErrorMessage(String msg)   { this.errorMessage = msg; }

    @Override
    public String toString() {
        return String.format("Test #%d [%s]", id, status);
    }
}
