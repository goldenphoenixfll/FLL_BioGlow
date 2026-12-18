from pybricks.tools import StopWatch, wait


def move_attachment(motor, speed, rotation_angle, timeout_ms=2000):
    """Move an attachment, braking early if it stalls or times out."""
    timer = StopWatch()
    motor.run_angle(speed=speed, rotation_angle=rotation_angle, wait=False)
    while not motor.done():
        if motor.stalled() or timer.time() >= timeout_ms:
            motor.brake()
            return
        wait(10)


def run1(hub, robot, left_motor, right_motor, attachment_motor_left, attachment_motor_right):
    drive_base = robot
    attachment_front = attachment_motor_right
    attachment_back = attachment_motor_left
    FULL_SPEED_DRIVE = 1000
    FULL_SPEED_D = 1000
    FULL_SPEED_C = 1000
    C_DEFAULT_PERCENT = 75
    CIRCUMFERENCE_CM = 6.2 * 3.1415926
    TURN_TIMEOUT_MS = 8000
    # the main program starts here.
    drive_base.use_gyro(True)
    # 700 mm: faster profile for long straight moves.
    drive_base.settings(straight_speed=600, straight_acceleration=1000)
    drive_base.straight(distance=700)
    drive_base.turn(angle=-90)
    # 400 mm: keep the faster profile.
    drive_base.settings(straight_speed=600, straight_acceleration=1000)
    drive_base.straight(distance=400)
    drive_base.turn(angle=-45)
    move_attachment(attachment_back, speed=200, rotation_angle=265)
    # Preserve the slower push approach on this 300 mm move.
    drive_base.settings(straight_speed=250, straight_acceleration=100)
    drive_base.straight(distance=-300)
    move_attachment(attachment_back, speed=800, rotation_angle=-300)
    # 50 mm remains at the shared default speed.
    drive_base.straight(distance=90)
    drive_base.turn(angle=-90)
    # 800 mm: faster profile for the long straight move.
    drive_base.settings(straight_speed=900, straight_acceleration=1000)
    drive_base.straight(distance=800)
