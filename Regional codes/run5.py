def run5(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base_ = robot
    attachment_front = attachment_motor_right
    atachment_back = attachment_motor_left
    # The main program starts here.
    drive_base_.settings(straight_speed=800)
    drive_base_.straight(285)
    drive_base_.straight(-420)
