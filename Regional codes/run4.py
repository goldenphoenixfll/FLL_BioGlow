def run4(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base = robot
    attachment_front = attachment_motor_right
    attachment_back = attachment_motor_left
    # The main program starts here.
    # exploding seeds
    # go to exploding seeds
    drive_base.use_gyro(True)
    drive_base.settings(straight_speed=500)
    drive_base.straight(70)
    drive_base.turn(45)
    drive_base.straight(360)
    # grab seed
    attachment_front.control.limits(acceleration=5000)
    attachment_front.run_angle(800, -150)
    drive_base.settings(straight_speed=1050)
    # go back
    drive_base.straight(-450)
    drive_base.turn(60)
    # push
    drive_base.settings(straight_speed=400)
    drive_base.use_gyro(False)
    drive_base.straight(650)
    drive_base.settings(straight_speed=800)
    drive_base.straight(-800)
