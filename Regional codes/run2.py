from pybricks.tools import wait


def run2(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base = robot
    attachment_back = attachment_motor_right
    attachment_front = attachment_motor_left
    hub.display.char("R")
    # The main program starts here.
    drive_base.settings(straight_speed=500)
    drive_base.straight(720)
    drive_base.turn(45)
    drive_base.straight(130)
    # Dump the keystone species with the back attachment.
    attachment_back.run_angle(400, 300)
    wait(500)
    attachment_back.run_angle(400, -300)
    # Back up.
    drive_base.straight(-80)
    # Do the cane mission.
    drive_base.turn(-135)
    drive_base.settings(straight_speed=400)
    # approach the cane with the front attachment.
    drive_base.straight(-110)
    drive_base.settings(straight_speed=220)
    # Lift the cane with the front attachment.
    attachment_front.run_angle(speed=500, rotation_angle=-100)

    drive_base.straight(90)
    drive_base.turn(90)
    # Go back home.
    drive_base.settings(straight_speed=800)
    drive_base.straight(-800)

    # Restore shared defaults so this profile does not carry into the next run.
    drive_base.settings(
        straight_speed=250,
        straight_acceleration=500,
        turn_rate=120,
        turn_acceleration=240,
    )
