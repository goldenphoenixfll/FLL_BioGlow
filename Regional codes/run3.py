from pybricks.tools import wait


def run3(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base = robot
    attachment_back = attachment_motor_left
    attachment_front = attachment_motor_right
    # The main program starts here.
    drive_base.use_gyro(True)
    # do the roof part biosymetry
    drive_base.straight(300)
    attachment_front.run_angle(500, 250)
    wait(100)
    # Back away slowly through the resistance, then restore the drive settings.
    previous_settings = drive_base.settings()
    drive_base.settings(straight_speed=100, straight_acceleration=200)
    try:
        drive_base.straight(-100)
    finally:
        drive_base.settings(*previous_settings)
    wait(100)
    attachment_front.run_angle(500, -360)
    # go back to home
    drive_base.straight(-300)
    # do the arc turn to left side
    drive_base.arc(100, 45)
    drive_base.straight(370)
    drive_base.turn(-45)
    drive_base.settings(straight_speed=1000, straight_acceleration=500)
    drive_base.straight(1200)
    drive_base.turn(-40)
    drive_base.straight(400)
    # Restore shared defaults so this profile does not carry into the next run.
    drive_base.settings(
        straight_speed=250,
        straight_acceleration=500,
        turn_rate=120,
        turn_acceleration=240,
    )
