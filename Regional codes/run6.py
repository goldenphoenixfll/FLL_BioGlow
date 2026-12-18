from pybricks.tools import StopWatch, wait

def run6(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base_ = robot
    attachment_front = attachment_motor_right
    atachment_back = attachment_motor_left
    # The main program starts here.
    drive_base_.use_gyro(True)

    def drive_straight(distance):
        if abs(distance) > 100:
            drive_base_.settings(straight_speed=600, straight_acceleration=1000)
        else:
            drive_base_.settings(straight_speed=250, straight_acceleration=500)
        drive_base_.straight(distance)

    def move_front_attachment(speed, rotation_angle, timeout_ms=2000):
        # Monitor the move so a jam cannot block the rest of the run.
        timer = StopWatch()
        attachment_front.run_angle(speed, rotation_angle, wait=False)
        while not attachment_front.done():
            if attachment_front.stalled() or timer.time() >= timeout_ms:
                attachment_front.brake()
                return
            wait(10)

    drive_straight(675)
    drive_base_.turn(90)
    # go to the first vine
    drive_straight(335)
    drive_base_.turn(-90)
    # lower the attachment to pick up the vine
    attachment_front.run_angle(500, 240)
    # go straight to the vine
    drive_straight(50)
    # up the arm to pick up the vine
    move_front_attachment(speed=500, rotation_angle=-120)
    # move back to release the vine
    drive_straight(-80)
    # reaching roots.
    drive_base_.turn(-90)
    # drive to the roots
    drive_straight(350)
    # turn to the roots
    drive_base_.turn(96)
    # lower the arm to pick up the roots
    attachment_front.run_angle(100, 130)
    # move to the roots
    drive_straight(105)
    attachment_front.control.limits(speed=1050, acceleration=2000)
    # up the arm to pick up the roots
    #attachment_front.run_angle(1000, -90)
    # lower the arm to pick up the roots
    #attachment_front.run_angle(500, 50)
    wait(100)
    # up the arm again
    move_front_attachment(speed=1050, rotation_angle=-350)
    # lucky leaves
    drive_straight(-50)
    # lower the arm
    wait(100)
    move_front_attachment(speed=400, rotation_angle=600)
        # up the arm again
    wait(100)
    move_front_attachment(speed=500, rotation_angle=-100)
    # left turn to go to the lucky leaves
    drive_base_.turn(-45)
    wait(500)
    drive_straight(180)
    # pick up the lucky leaves
    attachment_front.run_angle(500, -300)
    drive_straight(-160)
    drive_base_.turn(-135)
    # Drive back to home at full straight-line speed.
    drive_base_.settings(straight_speed=1000, straight_acceleration=1500)
    drive_base_.straight(600)
