/*   MIT License
 *   Copyright (c) [2026] [Base 10 Assets, LLC]
 *
 *   Permission is hereby granted, free of charge, to any person obtaining a copy
 *   of this software and associated documentation files (the "Software"), to deal
 *   in the Software without restriction, including without limitation the rights
 *   to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 *   copies of the Software, and to permit persons to whom the Software is
 *   furnished to do so, subject to the following conditions:

 *   The above copyright notice and this permission notice shall be included in all
 *   copies or substantial portions of the Software.

 *   THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 *   IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 *   FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 *   AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 *   LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 *   OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 *   SOFTWARE.
 */


package org.firstinspires.ftc.teamcode;

import static com.qualcomm.robotcore.hardware.DcMotor.ZeroPowerBehavior.BRAKE;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.hardware.CRServoImpl;
import com.qualcomm.robotcore.hardware.CRServoImplEx;
import java.util.Set;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.hardware.DcMotorImplEx;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.eventloop.opmode.OpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.hardware.PwmControl;


/*
 * This file includes a teleop (driver-controlled) file for the goBILDA® StarterBot for the
 * 2026-2027 FIRST® Tech Challenge. It leverages a differential/Skid-Steer system for robot mobility,
 * one motor driving an intake roller, two servos which pull elements out of corners, and a high-speed
 * launcher motor.
 *
 * Likely the most niche concept we'll use in this example is closed-loop motor velocity control.
 * This control method reads the current speed as reported by the motor's encoder and applies a varying
 * amount of power to reach, and then hold a target velocity. The FTC SDK calls this control method
 * "RUN_USING_ENCODER". This contrasts to the default "RUN_WITHOUT_ENCODER" where you control the power
 * applied to the motor directly.
 * Since the dynamics of a launcher wheel system varies greatly from those of most other FTC mechanisms,
 * we will also need to adjust the "PIDF" coefficients with some that are a better fit for our application.
 */

@TeleOp(name = "MainTeleop2", group = "StarterBot")
//@Disabled
public class MainTeleop2 extends OpMode {

    // Declare OpMode members.
    private DcMotorImplEx launcher;
    private DcMotor intake;
    public CRServoImplEx leftIntakeServo;
    public CRServoImplEx rightIntakeServo;
    public CRServoImplEx windmillServo;
    
    public DcMotor frontLeftMotor;
    public DcMotor backLeftMotor;
    public DcMotor frontRightMotor;
    public DcMotor backRightMotor;
    public boolean launcherOn = false;
    public boolean aPressed = false;

    /*
     * These two variables are used to control the velocity of the launcher motor.
     * They are both in encoder ticks per second. The motors we use in the FIRST Tech Challenge
     * have encoders with a resolution of 28 ticks per revolution. We can convert this to RPM
     * by dividing the value by 28, to get to revolutions per second, before multiplying by 60
     * to get revolutions per minute.
     * We pass the target velocity variable to our motor to set the goal. We use the min velocity
     * in the launch() function to only run the windmill servo when the motor is spinning fast
     * enough to make a successful throw.
     */

    // Create a variable to set to the intake.
    double intakePower;

    // Code to run ONCE when the driver hits INIT
    @Override
    public void init() {

        /*
         * Initialize the hardware variables. Note that the strings used here as parameters
         * to 'get' must correspond to the names assigned during the robot configuration
         * step.
         */
         
        frontLeftMotor = hardwareMap.dcMotor.get("frontLeftMotor");
        backLeftMotor = hardwareMap.dcMotor.get("backLeftMotor");
        frontRightMotor = hardwareMap.dcMotor.get("frontRightMotor");
        backRightMotor = hardwareMap.dcMotor.get("backRightMotor");
         
        frontRightMotor.setDirection(DcMotor.Direction.FORWARD);
        backRightMotor.setDirection(DcMotor.Direction.FORWARD);
        frontLeftMotor.setDirection(DcMotor.Direction.REVERSE);
        backLeftMotor.setDirection(DcMotor.Direction.REVERSE);
        
        intake = hardwareMap.get(DcMotor.class, "intake");
        launcher = hardwareMap.get(DcMotorImplEx.class, "launcher");
        windmillServo = hardwareMap.get(CRServoImplEx.class, "windmillServo");
        leftIntakeServo = hardwareMap.get(CRServoImplEx.class, "leftIntakeServo");
        rightIntakeServo = hardwareMap.get(CRServoImplEx.class, "rightIntakeServo");
        
        
        /*
         * Setting zeroPowerBehavior to BRAKE enables a "brake mode". This causes the motor to
         * slow down much faster when it is coasting. This creates a much more controllable
         * drivetrain. As the robot stops much quicker.
         */
        intake.setZeroPowerBehavior(BRAKE);
        frontLeftMotor.setZeroPowerBehavior(BRAKE);
        backLeftMotor.setZeroPowerBehavior(BRAKE);
        frontRightMotor.setZeroPowerBehavior(BRAKE);
        backLeftMotor.setZeroPowerBehavior(BRAKE);
        launcher.setZeroPowerBehavior(BRAKE);



        /*
         * Here we set our launcher to the RUN_USING_ENCODER runmode.
         * If you notice that you have no control over the velocity of the motor, it just jumps
         * right to a number much higher than your set point, make sure that your encoders are plugged
         * into the port right beside the motor itself. And that the motors polarity is consistent
         * through any wiring.
         */
        launcher.setMode(DcMotorEx.RunMode.STOP_AND_RESET_ENCODER);
        launcher.setDirection(DcMotorEx.Direction.FORWARD);

        //launcher.setPIDFCoefficients(DcMotorEx.RunMode.STOP_AND_RESET_ENCODER, new PIDFCoefficients(40, 0, 0, 12.5));

        // set Feeders to an initial value to initialize the servo controller
        leftIntakeServo.setPower(0);
        rightIntakeServo.setPower(0);
        windmillServo.setPower(0);
        
        /*
         * Much like our drivetrain motors, we set the right intake servo to reverse so that both
         * servos work to pull elements into the intake.
         */
        leftIntakeServo.setDirection(DcMotorSimple.Direction.FORWARD);
        rightIntakeServo.setDirection(DcMotorSimple.Direction.FORWARD);
        windmillServo.setDirection(DcMotorSimple.Direction.FORWARD);
        
        windmillServo.setPwmRange(new PwmControl.PwmRange(500, 2500));
        rightIntakeServo.setPwmRange(new PwmControl.PwmRange(500, 2500));
        leftIntakeServo.setPwmRange(new PwmControl.PwmRange(500, 2500));

        // Tell the driver that initialization is complete.
        telemetry.addData("Status", "Initialized");
    }

    // Code to run REPEATEDLY after the driver hits INIT, but before they hit START
     
    @Override
    public void init_loop() {
    }

    // Code to run ONCE when the driver hits START
     
    @Override
    public void start() {
    }
    
    // Code to run REPEATEDLY after the driver hits START but before they hit STOP
    
    @Override
    public void loop() {
        // TeleOp variables
        double y  = gamepad1.left_stick_y; // Remember, Y stick value is reversed
        double x  = -gamepad1.left_stick_x * 1.1; // Counteract imperfect strafing
        double rx = gamepad1.right_stick_x;
        
        // Set the intake power variable to equal the right trigger, minus the left trigger.
        if (gamepad1.right_trigger > 0.1){
            intake.setPower(1);
            //rightIntakeServo.setPower(1);
            //leftIntakeServo.setPower(-1);
        } else if (gamepad1.right_trigger <= 0.1 && gamepad1.left_trigger < 0.1){
            intake.setPower(0);
            //rightIntakeServo.setPower(0);
            //leftIntakeServo.setPower(0);
        }
        if (gamepad1.left_trigger > 0.1){
            intake.setPower(-1);
        }
         /* The launch() function handles setting motor velocity, and running the windmill servo
         *  to feed the elements into the launcher wheel.
         */
        launch();

        // This is math from GM0 to move via mecanum wheels
        double denominator = Math.max(Math.abs(y) + Math.abs(x) + Math.abs(rx), 1);
        double frontLeftPower  = (-y - x + rx*1.5) / denominator;
        double backLeftPower   = (-y + x + rx*1.5) / denominator;
        double frontRightPower = (-y + x - rx*1.5) / denominator;
        double backRightPower  = (-y - x - rx*1.5) / denominator;
    
        // Speed Modes: Right = fast / Left = slow
        if (gamepad1.right_bumper)
            {
                frontLeftMotor.setPower(frontLeftPower * 0.75);
                backLeftMotor.setPower(backLeftPower * 0.75);
                frontRightMotor.setPower(frontRightPower * 0.75);
                backRightMotor.setPower(backRightPower * 0.75);
            }
            else if (gamepad1.left_bumper)
            {
                frontLeftMotor.setPower(frontLeftPower * 0.33);
                backLeftMotor.setPower(backLeftPower * 0.33);
                frontRightMotor.setPower(frontRightPower * 0.33);
                backRightMotor.setPower(backRightPower * 0.33);
            }
            else
                frontLeftMotor.setPower(frontLeftPower);
                backLeftMotor.setPower(backLeftPower);
                frontRightMotor.setPower(frontRightPower);
                backRightMotor.setPower(backRightPower);
            {
                
        }

    }

    // Code to run ONCE after the driver hits STOP
    @Override
    public void stop() {
    }

    void launch() {
        // This activates the launcher when you press X, or A
        if (gamepad1.aWasPressed() || gamepad2.aWasPressed()) {
            launcherOn = !launcherOn;
        }

        if (launcherOn) {
            launcher.setVelocity(1200);
        } else {
            launcher.setVelocity(0);
        }

        // This spins the windmill when we press Circle, or B, and reverses on square, or x
        if (gamepad2.left_trigger > 0.1 || gamepad1.dpad_up) {
            windmillServo.setPower(gamepad2.left_trigger/2);
        }
        else if (gamepad1.b || gamepad2.b) {
            windmillServo.setPower(-0.4);
        }
         else {
            windmillServo.setPower(0);
        }
        
    }


}
