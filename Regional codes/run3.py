def run3(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base = robot
    attachment_back = attachment_motor_left
    attachment_front = attachment_motor_right
    # The main program starts here.
    drive_base.use_gyro(True)
    # do the roof part biosymetry
    drive_base.straight(300)
    attachment_front.run_angle(500, 250)
    drive_base.straight(-140)
    attachment_front.run_angle(500, -360)
    drive_base.straight(-350)
