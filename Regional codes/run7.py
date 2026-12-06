
def run7(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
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

    drive_straight(675)
    drive_base_.turn(90)
    # go to the first vine
    drive_straight(330)
    drive_base_.turn(-90)
    # lower the attachment to pick up the vine
    attachment_front.run_angle(500, 250)

    drive_straight(50)
    # up the arm to pick up the vine
    attachment_front.run_angle(500, -100)
    # move back to release the vine
    drive_straight(-100)
    # reaching roots.
    drive_base_.turn(-90)
    drive_straight(300)
    drive_base_.turn(90)
    # lower the arm to pick up the roots
    attachment_front.run_angle(100, 130)
    # move to the roots
    drive_straight(150)
    attachment_front.control.limits(acceleration=5000)
    # up the arm to pick up the roots
    attachment_front.run_angle(1000, -60)
    # lower the arm to pick up the roots
    attachment_front.run_angle(1000, 60)
    wait(50)
    # up the arm again
    attachment_front.run_angle(speed=1000, rotation_angle=-180)

    # lower the arm
    attachment_front.run_angle(speed=1000, rotation_angle=100)

    # lucky leaves
    drive_straight(-50)
    # left turn to go to the lucky leaves
    drive_base_.turn(-45)
    wait(3000)
    drive_straight(100)
    # pick up the lucky leaves
    attachment_front.run_angle(500, -180)
    drive_straight(-100)

    drive_base_.turn(-135)
    # Drive back to home at full straight-line speed.
    drive_base_.settings(straight_speed=1000, straight_acceleration=1500)
    drive_base_.straight(800)
