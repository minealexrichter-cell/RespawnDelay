package ru.example.respawndelay;

public class PossessionInput {

    public float forward;
    public float strafe;
    public boolean jumping;

    public void reset() {
        forward = 0;
        strafe = 0;
        jumping = false;
    }
}

