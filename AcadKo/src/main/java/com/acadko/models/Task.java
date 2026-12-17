/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.acadko.models;

import java.time.LocalDate;

public class Task {

    public int taskId;
    public String title, subject, priority;
    public LocalDate due;
    public boolean done;

    // For existing sample tasks
    public Task(String title, String subject, LocalDate due, String priority, boolean done) {
        this.taskId = -1;
        this.title = title;
        this.subject = subject;
        this.due = due;
        this.priority = priority;
        this.done = done;
    }

    // For tasks loaded from MySQL
    public Task(int taskId, String title, String subject, LocalDate due, String priority, boolean done) {
        this.taskId = taskId;
        this.title = title;
        this.subject = subject;
        this.due = due;
        this.priority = priority;
        this.done = done;
    }
}

